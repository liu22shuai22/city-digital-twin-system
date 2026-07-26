"""ADE20K 类别分组（SegFormer 输出 label id）。

使用 frozenset 提升 in 查找性能（O(1) hash 查找），
同时提供 numpy int32 数组版本供向量化计算使用。
"""

import numpy as np

# 天空 / 开敞
SKY: frozenset[int] = frozenset({2})

# 植被 / 绿视
VEGETATION: frozenset[int] = frozenset({4, 9, 17, 29, 66, 67, 71})

# 建筑围合
ENCLOSURE: frozenset[int] = frozenset(
    {0, 1, 5, 8, 14, 26, 34, 35, 42, 43, 44, 45, 46, 47, 48, 49, 50}
)

# 道路 / 地面（含室内外 floor，单独用于舒适度计算）
GROUND: frozenset[int] = frozenset(
    {3, 6, 11, 13, 28, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63, 64, 65}
)

# 户外道路/人行道（用于街景判定，不含易混淆的室内 floor）
OUTDOOR_PAVEMENT: frozenset[int] = frozenset(
    {6, 11, 13, 28, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63, 64, 65}
)

# 墙体 / 顶棚 — 室内常见
WALL: frozenset[int] = frozenset({0})
CEILING: frozenset[int] = frozenset({5})

# 街景指示（户外街道要素，舒适度计算用）
STREET: frozenset[int] = SKY | VEGETATION | GROUND | frozenset({1, 26})

# 户外街景判定（比 STREET 更严格）
OUTDOOR_STREET: frozenset[int] = SKY | VEGETATION | OUTDOOR_PAVEMENT | frozenset({1, 26})

# 室内 / 非街景
INDOOR: frozenset[int] = frozenset(
    {5, 7, 10, 15, 16, 18, 19, 20, 21, 22, 23, 24, 25, 27, 30, 31, 32, 33, 36, 37, 38, 39, 40, 41}
)

# 人物 / 车辆 — 不参与舒适度指标
PERSON: frozenset[int] = frozenset({12})
DYNAMIC: frozenset[int] = PERSON | frozenset({55, 59})  # person, car, bus

# ─── 预计算 numpy 数组版本（供 np.isin 使用，避免每次推理重复分配） ───
SKY_ARR: np.ndarray = np.array(sorted(SKY), dtype=np.int32)
VEGETATION_ARR: np.ndarray = np.array(sorted(VEGETATION), dtype=np.int32)
ENCLOSURE_ARR: np.ndarray = np.array(sorted(ENCLOSURE), dtype=np.int32)
GROUND_ARR: np.ndarray = np.array(sorted(GROUND), dtype=np.int32)
OUTDOOR_PAVEMENT_ARR: np.ndarray = np.array(sorted(OUTDOOR_PAVEMENT), dtype=np.int32)
OUTDOOR_STREET_ARR: np.ndarray = np.array(sorted(OUTDOOR_STREET), dtype=np.int32)
INDOOR_ARR: np.ndarray = np.array(sorted(INDOOR), dtype=np.int32)
DYNAMIC_ARR: np.ndarray = np.array(sorted(DYNAMIC), dtype=np.int32)
PERSON_ARR: np.ndarray = np.array(sorted(PERSON), dtype=np.int32)
