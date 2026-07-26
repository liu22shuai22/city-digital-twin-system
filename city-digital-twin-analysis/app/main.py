from __future__ import annotations

import logging
from contextlib import asynccontextmanager
from typing import AsyncIterator

from fastapi import FastAPI, File, UploadFile
from fastapi.middleware.cors import CORSMiddleware

from .analyzer import StreetSceneAnalyzer

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

analyzer = StreetSceneAnalyzer()


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncIterator[None]:
    """应用生命周期：启动时加载模型，关闭时释放资源。"""
    analyzer.load()
    yield
    # 关闭时可在此释放 GPU 显存等资源
    logger.info("Shutting down analysis service")


app = FastAPI(
    title="City Digital Twin Street Analysis",
    version="2.0.0",
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/health")
def health() -> dict:
    return {
        "status": "ok" if analyzer.ready else "loading",
        "modelReady": analyzer.ready,
        "engine": "segformer-b0-ade",
        "device": analyzer.device,
        "fp16": analyzer.use_fp16,
        "error": analyzer.load_error,
    }


@app.post("/analyze")
async def analyze(file: UploadFile = File(...)) -> dict:
    content = await file.read()
    if not content:
        return {
            "success": False,
            "isStreetView": False,
            "evaluation": "空文件",
            "errorMessage": "empty_file",
        }

    result = analyzer.analyze_bytes(content)
    return {
        "success": result.success,
        "isStreetView": result.is_street_view,
        "greenRatio": result.green_ratio,
        "openness": result.openness,
        "enclosure": result.enclosure,
        "comfortScore": result.comfort_score,
        "evaluation": result.evaluation,
        "errorMessage": result.error_message,
        "engine": result.engine,
    }


@app.post("/analyze/batch")
async def analyze_batch(files: list[UploadFile] = File(...)) -> dict:
    """批量分析接口，一次最多处理 10 张图片。"""
    max_batch = 10
    if len(files) > max_batch:
        return {
            "success": False,
            "errorMessage": f"batch_too_large: max {max_batch}",
            "results": [],
        }

    results = []
    for file in files:
        content = await file.read()
        if not content:
            results.append({
                "success": False,
                "isStreetView": False,
                "evaluation": "空文件",
                "errorMessage": "empty_file",
                "filename": file.filename,
            })
            continue

        result = analyzer.analyze_bytes(content)
        results.append({
            "success": result.success,
            "isStreetView": result.is_street_view,
            "greenRatio": result.green_ratio,
            "openness": result.openness,
            "enclosure": result.enclosure,
            "comfortScore": result.comfort_score,
            "evaluation": result.evaluation,
            "errorMessage": result.error_message,
            "engine": result.engine,
            "filename": file.filename,
        })

    return {
        "success": True,
        "total": len(results),
        "results": results,
    }
