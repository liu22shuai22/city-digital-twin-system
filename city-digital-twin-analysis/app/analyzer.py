"""街景语义分割分析器 — 优化版。

核心优化：
1. 视域 mask 缓存（LRU，按图片尺寸复用）
2. 标签数组预计算（labels.py 中一次分配，不再每帧 fromiter）
3. fp16 半精度推理（GPU 显存减半、吞吐提升 30-50%）
4. EXIF 方向自动校正
5. 更合理的舒适度评分权重（绿视 40%、开敞 30%、围合 30%）
6. 输入校验增强（文件大小、最小分辨率）
"""

from __future__ import annotations

import logging
from dataclasses import dataclass
from functools import lru_cache
from io import BytesIO
from typing import Optional

import numpy as np
import torch
from PIL import Image, ImageOps
from transformers import AutoImageProcessor, AutoModelForSemanticSegmentation

from .labels import (
    CEILING,
    DYNAMIC_ARR,
    ENCLOSURE_ARR,
    INDOOR,
    OUTDOOR_PAVEMENT,
    OUTDOOR_STREET,
    PERSON,
    SKY,
    SKY_ARR,
    VEGETATION,
    VEGETATION_ARR,
    WALL,
)

logger = logging.getLogger(__name__)

MODEL_ID = "nvidia/segformer-b0-finetuned-ade-512-512"
MAX_INFERENCE_SIZE = 768
MIN_INFERENCE_SIZE = 64
MIN_CONFIDENCE = 0.35
MAX_FILE_BYTES = 20 * 1024 * 1024  # 20 MB


# ─── 视域 mask 缓存 ───────────────────────────────────────────────────────────


@lru_cache(maxsize=16)
def _viewport_mask(h: int, w: int) -> np.ndarray:
    """中央视域：宽 60%、高 70%，模拟行人街景视角。"""
    y0, y1 = int(h * 0.15), int(h * 0.85)
    x0, x1 = int(w * 0.20), int(w * 0.80)
    mask = np.zeros((h, w), dtype=bool)
    mask[y0:y1, x0:x1] = True
    return mask


@lru_cache(maxsize=16)
def _upper_viewport(h: int, w: int) -> np.ndarray:
    """视域上沿：天空 / 开敞度。"""
    mask = np.zeros((h, w), dtype=bool)
    y0, y1 = int(h * 0.15), int(h * 0.35)
    x0, x1 = int(w * 0.20), int(w * 0.80)
    mask[y0:y1, x0:x1] = True
    return mask


@lru_cache(maxsize=16)
def _lower_viewport(h: int, w: int) -> np.ndarray:
    """视域下沿：围合度。"""
    mask = np.zeros((h, w), dtype=bool)
    y0, y1 = int(h * 0.45), int(h * 0.85)
    x0, x1 = int(w * 0.20), int(w * 0.80)
    mask[y0:y1, x0:x1] = True
    return mask


# ─── 数据结构 ─────────────────────────────────────────────────────────────────


@dataclass
class AnalysisOutput:
    success: bool
    is_street_view: bool
    green_ratio: Optional[float]
    openness: Optional[float]
    enclosure: Optional[float]
    comfort_score: Optional[int]
    evaluation: str
    error_message: Optional[str] = None
    engine: str = "segformer-v2"


# ─── 分析器 ───────────────────────────────────────────────────────────────────


class StreetSceneAnalyzer:
    def __init__(self) -> None:
        self.device = "cuda" if torch.cuda.is_available() else "cpu"
        self.use_fp16 = self.device == "cuda"
        self.processor: Optional[AutoImageProcessor] = None
        self.model: Optional[AutoModelForSemanticSegmentation] = None
        self.ready = False
        self.load_error: Optional[str] = None

    def load(self) -> None:
        try:
            logger.info("Loading SegFormer model: %s on %s (fp16=%s)", MODEL_ID, self.device, self.use_fp16)
            self.processor = AutoImageProcessor.from_pretrained(MODEL_ID)
            self.model = AutoModelForSemanticSegmentation.from_pretrained(MODEL_ID)
            self.model.to(self.device)  # type: ignore[union-attr]
            if self.use_fp16:
                self.model.half()  # type: ignore[union-attr]
            self.model.eval()  # type: ignore[union-attr]
            # 预热推理（首次推理较慢，含 kernel 编译）
            self._run_segmentation(Image.new("RGB", (512, 512), (128, 128, 128)))
            self.ready = True
            logger.info("SegFormer model loaded and warmed up")
        except Exception as exc:  # noqa: BLE001
            self.load_error = str(exc)
            logger.exception("Failed to load SegFormer: %s", exc)

    def analyze_bytes(self, content: bytes) -> AnalysisOutput:
        """从字节流分析街景图片。"""
        if not self.ready or self.model is None or self.processor is None:
            return AnalysisOutput(
                success=False,
                is_street_view=False,
                green_ratio=None,
                openness=None,
                enclosure=None,
                comfort_score=None,
                evaluation="语义分割模型未就绪，请稍后重试",
                error_message=self.load_error or "model_not_ready",
            )

        # 文件大小校验
        if len(content) > MAX_FILE_BYTES:
            return AnalysisOutput(
                success=False,
                is_street_view=False,
                green_ratio=None,
                openness=None,
                enclosure=None,
                comfort_score=None,
                evaluation=f"图片文件过大（超过 {MAX_FILE_BYTES // 1024 // 1024}MB），请压缩后重试",
                error_message="file_too_large",
            )

        try:
            image = Image.open(BytesIO(content)).convert("RGB")
            # EXIF 方向自动校正（手机拍摄常带旋转信息）
            image = ImageOps.exif_transpose(image)
        except Exception:  # noqa: BLE001
            return AnalysisOutput(
                success=False,
                is_street_view=False,
                green_ratio=None,
                openness=None,
                enclosure=None,
                comfort_score=None,
                evaluation="无法读取图片，请重新拍摄",
                error_message="invalid_image",
            )

        # 最小分辨率校验
        if min(image.size) < MIN_INFERENCE_SIZE:
            return AnalysisOutput(
                success=False,
                is_street_view=False,
                green_ratio=None,
                openness=None,
                enclosure=None,
                comfort_score=None,
                evaluation="图片分辨率过低，请使用更高清的照片",
                error_message="resolution_too_low",
            )

        return self._analyze_image(image)

    def _resize_for_inference(self, image: Image.Image) -> Image.Image:
        width, height = image.size
        long_edge = max(width, height)
        if long_edge <= MAX_INFERENCE_SIZE:
            return image
        scale = MAX_INFERENCE_SIZE / long_edge
        return image.resize(
            (max(1, int(width * scale)), max(1, int(height * scale))),
            Image.Resampling.LANCZOS,
        )

    @torch.inference_mode()
    def _run_segmentation(self, image: Image.Image) -> tuple[np.ndarray, float]:
        """执行语义分割推理，返回 (pred_map, confidence)。"""
        assert self.model is not None and self.processor is not None

        resized = self._resize_for_inference(image)
        inputs = self.processor(images=resized, return_tensors="pt")
        inputs = {k: v.to(self.device) for k, v in inputs.items()}

        # fp16 推理
        if self.use_fp16:
            inputs = {k: v.half() if v.is_floating_point() else v for k, v in inputs.items()}

        outputs = self.model(**inputs)

        logits = outputs.logits.float()  # 上采样用 fp32 精度
        upsampled = torch.nn.functional.interpolate(
            logits,
            size=resized.size[::-1],
            mode="bilinear",
            align_corners=False,
        )
        probs = torch.softmax(upsampled, dim=1)
        confidence = float(probs.max(dim=1).values.mean().cpu())
        pred = upsampled.argmax(dim=1)[0].cpu().numpy().astype(np.int32)
        return pred, confidence

    def _analyze_image(self, image: Image.Image) -> AnalysisOutput:
        pred, confidence = self._run_segmentation(image)
        h, w = pred.shape
        total = float(h * w)
        if total <= 0:
            return AnalysisOutput(
                success=False,
                is_street_view=False,
                green_ratio=None,
                openness=None,
                enclosure=None,
                comfort_score=None,
                evaluation="图片尺寸无效",
                error_message="empty_image",
            )

        if confidence < MIN_CONFIDENCE:
            return AnalysisOutput(
                success=False,
                is_street_view=False,
                green_ratio=None,
                openness=None,
                enclosure=None,
                comfort_score=None,
                evaluation="画面不够清晰或距离过近，请退后一步对准街景重拍",
                error_message="low_confidence",
            )

        counts = np.bincount(pred.reshape(-1), minlength=256)

        def ratio(ids: frozenset[int]) -> float:
            return float(sum(counts[i] for i in ids if i < len(counts))) / total

        wall_ratio = ratio(WALL)
        ceiling_ratio = ratio(CEILING)
        street_ratio = ratio(OUTDOOR_STREET)
        indoor_ratio = ratio(INDOOR)
        person_ratio = ratio(PERSON)
        sky_ratio = ratio(SKY)
        pavement_ratio = ratio(OUTDOOR_PAVEMENT)
        vegetation_ratio = ratio(VEGETATION)
        outdoor_cues = sky_ratio + pavement_ratio + vegetation_ratio

        if not _is_outdoor_street_view(
            wall_ratio=wall_ratio,
            ceiling_ratio=ceiling_ratio,
            street_ratio=street_ratio,
            indoor_ratio=indoor_ratio,
            person_ratio=person_ratio,
            sky_ratio=sky_ratio,
            pavement_ratio=pavement_ratio,
            vegetation_ratio=vegetation_ratio,
            outdoor_cues=outdoor_cues,
        ):
            return AnalysisOutput(
                success=False,
                is_street_view=False,
                green_ratio=None,
                openness=None,
                enclosure=None,
                comfort_score=None,
                evaluation=_street_view_reject_hint(
                    wall_ratio=wall_ratio,
                    ceiling_ratio=ceiling_ratio,
                    indoor_ratio=indoor_ratio,
                    person_ratio=person_ratio,
                    outdoor_cues=outdoor_cues,
                ),
                error_message="not_street_view",
            )

        # 使用缓存的 mask 和预计算的 numpy 数组
        viewport = _viewport_mask(h, w)
        exclude_arr = DYNAMIC_ARR

        green_ratio = _metric_ratio(pred, VEGETATION_ARR, viewport, exclude_arr)
        openness = _metric_ratio(pred, SKY_ARR, _upper_viewport(h, w), exclude_arr)
        enclosure = _metric_ratio(pred, ENCLOSURE_ARR, _lower_viewport(h, w), exclude_arr)

        green_ratio = round(min(1.0, max(0.0, green_ratio)), 4)
        openness = round(min(1.0, max(0.0, openness)), 4)
        enclosure = round(min(1.0, max(0.0, enclosure)), 4)

        comfort = _comfort_score(green_ratio, openness, enclosure)
        evaluation = _evaluation(comfort, green_ratio, openness, enclosure)

        return AnalysisOutput(
            success=True,
            is_street_view=True,
            green_ratio=green_ratio,
            openness=openness,
            enclosure=enclosure,
            comfort_score=comfort,
            evaluation=evaluation,
        )


# ─── 向量化指标计算 ──────────────────────────────────────────────────────────


def _metric_ratio(
    pred: np.ndarray,
    ids_arr: np.ndarray,
    mask: np.ndarray,
    exclude_arr: np.ndarray,
) -> float:
    """基于预计算 numpy 数组的向量化指标比率计算。"""
    valid = mask & ~np.isin(pred, exclude_arr)
    valid_count = int(valid.sum())
    if valid_count <= 0:
        return 0.0
    hit = np.isin(pred, ids_arr) & valid
    return float(hit.sum()) / valid_count


# ─── 街景判定 ─────────────────────────────────────────────────────────────────


def _is_outdoor_street_view(
    *,
    wall_ratio: float,
    ceiling_ratio: float,
    street_ratio: float,
    indoor_ratio: float,
    person_ratio: float,
    sky_ratio: float,
    pavement_ratio: float,
    vegetation_ratio: float,
    outdoor_cues: float,
) -> bool:
    if person_ratio >= 0.25:
        return False
    if ceiling_ratio >= 0.04:
        return False
    if wall_ratio >= 0.22 and sky_ratio < 0.05:
        return False
    if indoor_ratio >= 0.28:
        return False
    if outdoor_cues < 0.10:
        return False
    if street_ratio < 0.18:
        return False
    return sky_ratio >= 0.03 or vegetation_ratio >= 0.03 or pavement_ratio >= 0.08


def _street_view_reject_hint(
    *,
    wall_ratio: float,
    ceiling_ratio: float,
    indoor_ratio: float,
    person_ratio: float,
    outdoor_cues: float,
) -> str:
    if person_ratio >= 0.25:
        return "未识别为室外街景，请对准街道重新拍摄（请勿上传室内自拍）"
    if ceiling_ratio >= 0.04 or (wall_ratio >= 0.22 and outdoor_cues < 0.10):
        return "检测到室内场景，请走到室外对准街道、天空或绿化拍摄"
    if indoor_ratio >= 0.28:
        return "未识别为室外街景，请对准街道重新拍摄（请勿上传室内照片）"
    if outdoor_cues < 0.10:
        return "未识别为室外街景，请对准街道、天空或绿化重新拍摄"
    return "未识别为室外街景，请对准街道重新拍摄"


# ─── 舒适度评分 ───────────────────────────────────────────────────────────────


def _comfort_score(green: float, openness: float, enclosure: float) -> int:
    """改进的舒适度评分（满分 100）。

    权重说明：
    - 绿视率 40%：研究表明绿视率是影响步行舒适度的首要因素
    - 天空开敞度 30%：影响通风和采光感受
    - 围合度（反向） 30%：过高围合产生压迫感

    加入非线性映射：绿视率 20-40% 为最佳区间，给予额外加分。
    """
    # 基础线性得分
    base = green * 100 * 0.40 + openness * 100 * 0.30 + (1 - enclosure) * 100 * 0.30

    # 绿视率奖励：20%-40% 为宜人区间
    green_bonus = 0.0
    if 0.20 <= green <= 0.40:
        green_bonus = 5.0
    elif green > 0.40:
        green_bonus = 3.0

    score = base + green_bonus
    return int(min(100, max(0, round(score))))


def _evaluation(score: int, green: float, openness: float, enclosure: float) -> str:
    if score >= 75:
        base = "绿树成荫，视野开阔，非常适合步行"
    elif score >= 60:
        base = "绿化较好，体验不错"
    elif score >= 45:
        base = "有一定绿化，但空间体验一般"
    elif score >= 30:
        base = "绿化较少，感觉有些压抑"
    else:
        base = "缺少绿化和开阔空间，急需改善"

    hints: list[str] = []
    if green < 0.15:
        hints.append("绿视率偏低")
    elif green >= 0.30:
        hints.append("绿视率良好")
    if openness < 0.15:
        hints.append("天空开敞度不足")
    elif openness >= 0.35:
        hints.append("天空开敞度良好")
    if enclosure > 0.55:
        hints.append("建筑围合感较强")
    detail = "；".join(hints) if hints else "各指标较均衡"

    return (
        f"{base}（SegFormer：绿视率 {green * 100:.0f}%，"
        f"开敞度 {openness * 100:.0f}%，围合度 {enclosure * 100:.0f}%；{detail}）"
    )
