#!/usr/bin/env python3
"""
从 OpenStreetMap 抓取辽宁省 14 个地级市的路网与 POI，
生成 GeoJSON 与 MySQL UPSERT SQL（供 MySQL Workbench 执行）。

用法：
  python tools/import_vitality/fetch_liaoning.py
  python tools/import_vitality/fetch_liaoning.py --city 大连
  python tools/import_vitality/fetch_liaoning.py --dry-run

输出目录（已 gitignore）：
  tools/import_vitality/out/
    geojson/roads_<city>.geojson
    geojson/pois_<city>.geojson
    geojson/points_<city>.geojson
    sql/liaoning_<city>.sql
    sql/liaoning_all.sql          ← Workbench 一键执行（SOURCE 各城市）
"""

from __future__ import annotations

import argparse
import json
import math
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any, Dict, Iterable, List, Optional, Tuple

# 复用 import_vitality 中的 SQL 生成逻辑
SCRIPT_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))
from import_vitality import (  # noqa: E402
    WEIGHTS,
    calc_vitality,
    emit_pois,
    emit_points,
    emit_roads,
    sql_escape,
)

OVERPASS_URL = "https://overpass.kumi.systems/api/interpreter"
OUT_DIR = SCRIPT_DIR / "out"
GEO_DIR = OUT_DIR / "geojson"
SQL_DIR = OUT_DIR / "sql"
START_ID = 100001

# 辽宁省 14 个地级市（bbox: west,south,east,north）
LIAONING_CITIES: Dict[str, Tuple[float, float, float, float]] = {
    "沈阳": (122.35, 41.15, 123.85, 43.05),
    "大连": (120.85, 38.75, 123.45, 40.25),
    "鞍山": (122.35, 40.25, 123.85, 41.55),
    "抚顺": (123.45, 41.45, 125.25, 42.55),
    "本溪": (123.45, 40.65, 125.45, 41.55),
    "丹东": (123.55, 39.75, 125.55, 41.05),
    "锦州": (120.75, 40.45, 122.35, 42.05),
    "营口": (121.75, 39.85, 122.85, 40.85),
    "阜新": (120.95, 41.75, 122.55, 42.85),
    "辽阳": (122.75, 40.75, 123.65, 41.55),
    "盘锦": (121.45, 40.65, 122.45, 41.35),
    "铁岭": (123.45, 41.95, 125.25, 43.05),
    "朝阳": (119.45, 40.75, 121.55, 42.55),
    "葫芦岛": (119.45, 39.85, 121.25, 41.25),
}

ROAD_TYPES = {
    "motorway",
    "trunk",
    "primary",
    "secondary",
    "tertiary",
    "residential",
    "unclassified",
    "living_street",
}

POI_QUERIES = [
    ('node["amenity"="hospital"]', "hospital", "医院"),
    ('node["amenity"="clinic"]', "hospital", "诊所"),
    ('node["amenity"="school"]', "school", "学校"),
    ('node["amenity"="university"]', "school", "高校"),
    ('node["amenity"="college"]', "school", "学院"),
    ('node["leisure"="park"]', "park", "公园"),
    ('node["shop"="supermarket"]', "supermarket", "超市"),
    ('node["shop"="convenience"]', "supermarket", "便利店"),
    ('node["amenity"="restaurant"]', "restaurant", "餐厅"),
    ('node["amenity"="fast_food"]', "restaurant", "快餐"),
    ('node["highway"="bus_stop"]', "bus_stop", "公交站"),
    ('node["amenity"="police"]', "police", "公安"),
    ('node["amenity"="fire_station"]', "fire_station", "消防站"),
    ('node["leisure"="fitness_centre"]', "gym", "健身"),
    ('node["leisure"="sports_centre"]', "gym", "体育"),
    ('node["railway"="station"]["station"="subway"]', "metro", "地铁"),
    ('node["railway"="station"]["station"="light_rail"]', "metro", "轻轨"),
]


def haversine_m(a: Tuple[float, float], b: Tuple[float, float]) -> float:
    lng1, lat1 = a
    lng2, lat2 = b
    r = 6371000.0
    p1, p2 = math.radians(lat1), math.radians(lat2)
    dphi = math.radians(lat2 - lat1)
    dlmb = math.radians(lng2 - lng1)
    h = math.sin(dphi / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dlmb / 2) ** 2
    return 2 * r * math.asin(math.sqrt(h))


def interpolate_line(coords: List[List[float]], step_m: float = 400.0) -> List[Tuple[float, float]]:
    """沿 LineString 按固定间距采样点。"""
    if len(coords) < 2:
        return [(coords[0][0], coords[0][1])] if coords else []

    samples: List[Tuple[float, float]] = []
    carry = 0.0
    for i in range(1, len(coords)):
        a = (coords[i - 1][0], coords[i - 1][1])
        b = (coords[i][0], coords[i][1])
        seg_len = haversine_m(a, b)
        if seg_len < 1:
            continue
        t = (step_m - carry) / seg_len if carry > 0 else 0.0
        while t <= 1.0:
            lng = a[0] + t * (b[0] - a[0])
            lat = a[1] + t * (b[1] - a[1])
            samples.append((lng, lat))
            t += step_m / seg_len
        carry = (carry + seg_len) % step_m
    return samples


def pseudo_metrics(lng: float, lat: float) -> Dict[str, float]:
    """坐标确定性伪随机指标（0–1），便于全省覆盖时生成合理活力分。"""
    seed = math.sin(lng * 1000 + lat * 777) * 10000
    base = seed - math.floor(seed)

    def band(offset: float, lo: float, hi: float) -> float:
        v = base + offset
        v = v - math.floor(v)
        return lo + v * (hi - lo)

    green = band(0.11, 0.12, 0.42)
    openness = band(0.23, 0.30, 0.65)
    enclosure = band(0.37, 0.30, 0.60)
    poi_mix = band(0.49, 0.25, 0.65)
    sign_density = band(0.61, 0.20, 0.70)
    return {
        "green_ratio": round(green, 4),
        "openness": round(openness, 4),
        "enclosure": round(enclosure, 4),
        "poi_mix": round(poi_mix, 4),
        "sign_density": round(sign_density, 4),
    }


def overpass_query(query: str, retries: int = 3) -> Dict[str, Any]:
    data = urllib.parse.urlencode({"data": query}).encode("utf-8")
    req = urllib.request.Request(OVERPASS_URL, data=data, method="POST")
    req.add_header("User-Agent", "CityDigitalTwin/1.0 (liaoning-import)")
    for attempt in range(retries):
        try:
            with urllib.request.urlopen(req, timeout=300) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except (urllib.error.URLError, TimeoutError) as exc:
            if attempt == retries - 1:
                raise
            wait = 5 * (attempt + 1)
            print(f"  Overpass 重试 ({attempt + 1}/{retries})，等待 {wait}s: {exc}")
            time.sleep(wait)
    raise RuntimeError("Overpass 请求失败")


def build_road_query(bbox: Tuple[float, float, float, float]) -> str:
    w, s, e, n = bbox
    types = "|".join(ROAD_TYPES)
    return f"""
[out:json][timeout:180];
(
  way["highway"~"^({types})$"]({s},{w},{n},{e});
);
out body;
>;
out skel qt;
"""


def build_poi_query(bbox: Tuple[float, float, float, float]) -> str:
    w, s, e, n = bbox
    parts = [f"  {tag}({s},{w},{n},{e});" for tag, _, _ in POI_QUERIES]
    body = "\n".join(parts)
    return f"""
[out:json][timeout:120];
(
{body}
);
out body;
"""


def parse_roads(osm: Dict[str, Any], city: str, id_offset: int) -> Tuple[List[Dict], int]:
    nodes: Dict[int, Tuple[float, float]] = {}
    for el in osm.get("elements", []):
        if el.get("type") == "node":
            nodes[el["id"]] = (el["lon"], el["lat"])

    features: List[Dict] = []
    rid = id_offset
    for el in osm.get("elements", []):
        if el.get("type") != "way":
            continue
        tags = el.get("tags") or {}
        highway = tags.get("highway", "residential")
        if highway not in ROAD_TYPES:
            continue
        coords = []
        for nid in el.get("nodes", []):
            if nid in nodes:
                lng, lat = nodes[nid]
                coords.append([lng, lat])
        if len(coords) < 2:
            continue
        name = tags.get("name") or tags.get("name:zh") or f"{city}-{highway}-{rid}"
        features.append(
            {
                "type": "Feature",
                "geometry": {"type": "LineString", "coordinates": coords},
                "properties": {
                    "db_id": rid,
                    "osm_id": str(el["id"]),
                    "name": name[:150],
                    "road_type": highway,
                },
            }
        )
        rid += 1
    return features, rid


def parse_pois(osm: Dict[str, Any], city: str, id_offset: int) -> Tuple[List[Dict], int]:
    tag_to_cat = {tag: (cat, sub) for tag, cat, sub in POI_QUERIES}
    features: List[Dict] = []
    pid = id_offset
    seen: set = set()

    for el in osm.get("elements", []):
        if el.get("type") != "node":
            continue
        tags = el.get("tags") or {}
        category = None
        sub = ""
        for tag_expr, cat, default_sub in POI_QUERIES:
            key_val = tag_expr.replace('node["', "").replace('"]', "").split('"]["')
            matched = True
            for kv in key_val:
                k, v = kv.split('="')
                v = v.rstrip('"')
                if tags.get(k) != v:
                    matched = False
                    break
            if matched:
                category = cat
                sub = tags.get("amenity") or tags.get("shop") or tags.get("leisure") or default_sub
                break
        if not category:
            continue
        oid = el["id"]
        if oid in seen:
            continue
        seen.add(oid)
        name = tags.get("name") or tags.get("name:zh") or f"{city}-{sub}-{pid}"
        addr = tags.get("addr:city") or tags.get("addr:district") or city
        features.append(
            {
                "type": "Feature",
                "geometry": {"type": "Point", "coordinates": [el["lon"], el["lat"]]},
                "properties": {
                    "db_id": pid,
                    "name": name[:200],
                    "category": category,
                    "sub_category": sub[:50],
                    "address": addr[:300],
                },
            }
        )
        pid += 1
    return features, pid


def generate_street_points(
    road_features: List[Dict], city: str, id_offset: int, step_m: float = 400.0
) -> Tuple[List[Dict], int]:
    features: List[Dict] = []
    sid = id_offset
    seq = 1
    for feat in road_features:
        coords = feat["geometry"]["coordinates"]
        road_id = feat["properties"]["db_id"]
        for lng, lat in interpolate_line(coords, step_m):
            metrics = pseudo_metrics(lng, lat)
            vitality = calc_vitality(
                metrics["green_ratio"],
                metrics["openness"],
                metrics["enclosure"],
                metrics["poi_mix"],
                metrics["sign_density"],
            )
            features.append(
                {
                    "type": "Feature",
                    "geometry": {"type": "Point", "coordinates": [lng, lat]},
                    "properties": {
                        "db_id": sid,
                        "road_id": road_id,
                        **metrics,
                        "vitality_score": vitality,
                    },
                }
            )
            sid += 1
            seq += 1
    return features, sid


def save_geojson(path: Path, features: List[Dict]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(
        json.dumps({"type": "FeatureCollection", "features": features}, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )


def city_to_sql(
    city: str,
    road_features: List[Dict],
    poi_features: List[Dict],
    point_features: List[Dict],
    start_id: int,
) -> Tuple[str, int]:
    stmts: List[str] = [
        f"-- 辽宁省 · {city}",
        f"-- roads: {len(road_features)}, pois: {len(poi_features)}, points: {len(point_features)}",
        "",
    ]
    next_id = start_id
    if road_features:
        road_stmts, next_id = emit_roads(road_features, next_id)
        stmts.extend(road_stmts)
        stmts.append("")
    if poi_features:
        poi_stmts, next_id = emit_pois(poi_features, next_id)
        stmts.extend(poi_stmts)
        stmts.append("")
    if point_features:
        point_stmts, next_id = emit_points(point_features, next_id)
        stmts.extend(point_stmts)
        stmts.append("")
    return "\n".join(stmts), next_id


def process_city(city: str, bbox: Tuple[float, float, float, float], start_id: int, dry_run: bool) -> int:
    print(f"\n=== {city} ===")
    if dry_run:
        print(f"  bbox: {bbox}, start_id={start_id}")
        return start_id + 5000

    print("  抓取路网…")
    road_osm = overpass_query(build_road_query(bbox))
    road_features, next_id = parse_roads(road_osm, city, start_id)
    print(f"  道路: {len(road_features)}")

    print("  抓取 POI…")
    poi_osm = overpass_query(build_poi_query(bbox))
    poi_features, next_id = parse_pois(poi_osm, city, next_id)
    print(f"  POI: {len(poi_features)}")

    print("  生成街景采样点…")
    point_features, next_id = generate_street_points(road_features, city, next_id)
    print(f"  街景点: {len(point_features)}")

    save_geojson(GEO_DIR / f"roads_{city}.geojson", road_features)
    save_geojson(GEO_DIR / f"pois_{city}.geojson", poi_features)
    save_geojson(GEO_DIR / f"points_{city}.geojson", point_features)

    sql_body, next_id = city_to_sql(city, road_features, poi_features, point_features, start_id)
    sql_path = SQL_DIR / f"liaoning_{city}.sql"
    sql_path.write_text(
        "\n".join(
            [
                f"-- generated by fetch_liaoning.py · {city}",
                "USE Urban_twin;",
                "",
                sql_body,
            ]
        )
        + "\n",
        encoding="utf-8",
    )
    print(f"  已写入 {sql_path.name}")
    time.sleep(2)  # 礼貌性间隔，避免 Overpass 限流
    return next_id


def write_master_sql(cities: Iterable[str]) -> Path:
    SQL_DIR.mkdir(parents=True, exist_ok=True)
    master = SQL_DIR / "liaoning_all.sql"
    lines = [
        "-- ============================================================",
        "-- 辽宁省全省数据导入（MySQL Workbench 执行）",
        "-- 用法：File → Open SQL Script → 选中本文件 → Execute",
        "-- 或逐城市执行 sql/liaoning_<城市>.sql",
        "-- id 段：100001+（不与演示 900xx 冲突）",
        "-- ============================================================",
        "",
        "USE Urban_twin;",
        "",
        "-- 可选：清除旧导入（id >= 100001）",
        "-- DELETE FROM street_view_points WHERE id >= 100001;",
        "-- DELETE FROM pois WHERE id >= 100001;",
        "-- DELETE FROM roads WHERE id >= 100001;",
        "",
    ]
    for city in cities:
        rel = f"liaoning_{city}.sql"
        lines.append(f"-- {city}")
        lines.append(f"SOURCE {SQL_DIR.as_posix()}/{rel};")
        lines.append("")
    master.write_text("\n".join(lines), encoding="utf-8")
    return master


def write_workbench_readme() -> None:
    readme = OUT_DIR / "WORKBENCH导入说明.md"
    readme.write_text(
        """# 辽宁省数据 · MySQL Workbench 导入说明

## 1. 生成数据（在项目根目录执行）

```bash
python tools/import_vitality/fetch_liaoning.py
```

仅导入单个城市（更快，便于试跑）：

```bash
python tools/import_vitality/fetch_liaoning.py --city 大连
```

## 2. 在 Workbench 中导入

### 方式 A：逐城市导入（推荐，文件较小）

1. 打开 MySQL Workbench，连接到本地 `Urban_twin` 库
2. **File → Open SQL Script**
3. 选择 `tools/import_vitality/out/sql/liaoning_大连.sql`（或其他城市）
4. 点击 ⚡ **Execute**（或 Ctrl+Shift+Enter）
5. 对其余 13 个城市重复 3–4 步

### 方式 B：合并执行

若 Workbench 支持 `SOURCE`，可打开 `liaoning_all.sql`；Windows 下若 SOURCE 失败，请用方式 A。

## 3. 导入后验证

```sql
USE Urban_twin;
SELECT COUNT(*) AS roads FROM roads WHERE id >= 100001;
SELECT COUNT(*) AS pois FROM pois WHERE id >= 100001;
SELECT COUNT(*) AS points FROM street_view_points WHERE id >= 100001;
```

## 4. 更新 H5 地图中心（可选）

全省视野可在 `.env.development` 中设置：

```
VITE_CITY_NAME=辽宁
VITE_MAP_CENTER_LNG=122.6
VITE_MAP_CENTER_LAT=41.3
VITE_MAP_CENTER_LABEL=辽宁省
```

## 数据来源

OpenStreetMap © 贡献者，通过 Overpass API 抓取。
街景指标为基于坐标的合成值（非真实街景照片分析），用于演示全省覆盖。
""",
        encoding="utf-8",
    )


def main() -> None:
    parser = argparse.ArgumentParser(description="抓取辽宁省 OSM 数据并生成 Workbench SQL")
    parser.add_argument("--city", help="仅处理指定城市（如 大连）")
    parser.add_argument("--dry-run", action="store_true", help="只打印计划，不请求 Overpass")
    parser.add_argument("--start-id", type=int, default=START_ID)
    args = parser.parse_args()

    cities = LIAONING_CITIES
    if args.city:
        if args.city not in cities:
            print(f"未知城市: {args.city}，可选: {', '.join(cities)}")
            sys.exit(1)
        cities = {args.city: cities[args.city]}

    GEO_DIR.mkdir(parents=True, exist_ok=True)
    SQL_DIR.mkdir(parents=True, exist_ok=True)

    next_id = args.start_id
    for city, bbox in cities.items():
        next_id = process_city(city, bbox, next_id, args.dry_run)

    if not args.dry_run:
        write_master_sql(cities.keys())
        write_workbench_readme()
        print(f"\n完成。SQL 目录: {SQL_DIR}")
        print(f"Workbench 说明: {OUT_DIR / 'WORKBENCH导入说明.md'}")
    else:
        print(f"\n[dry-run] 将处理 {len(cities)} 个城市，起始 id={args.start_id}")


if __name__ == "__main__":
    main()
