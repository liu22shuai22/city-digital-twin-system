#!/usr/bin/env python3
"""
将 GeoJSON / CSV 批量转为 MySQL UPSERT SQL，写入 roads / pois / street_view_points。

用法示例：
  python tools/import_vitality/import_vitality.py \\
    --points tools/import_vitality/samples/street_points.geojson \\
    --pois tools/import_vitality/samples/pois.geojson \\
    --roads tools/import_vitality/samples/roads.geojson \\
    --out tools/import_vitality/out_import.sql

  mysql -u root -p Urban_twin < tools/import_vitality/out_import.sql

说明：
  - 坐标一律 WGS-84（lng, lat）
  - green_ratio / openness / enclosure / poi_mix / sign_density 为 0–1
  - vitality_score 缺省时按与后端一致的权重公式计算为 0–100
"""

from __future__ import annotations

import argparse
import csv
import json
import math
from pathlib import Path
from typing import Any, Dict, Iterable, List, Optional, Tuple


# 与 VitalityServiceImpl / sys_config 默认权重一致
WEIGHTS = {
    "green": 0.30,
    "openness": 0.15,
    "poi_mix": 0.20,
    "sign": 0.20,
    "enclosure": 0.15,
}


def clamp01(v: float) -> float:
    return max(0.0, min(1.0, v))


def clamp100(v: float) -> float:
    return max(0.0, min(100.0, v))


def calc_vitality(
    green: float,
    openness: float,
    enclosure: float,
    poi_mix: float,
    sign_density: float,
) -> float:
    g = clamp01(green) * 100
    o = clamp01(openness) * 100
    e = clamp01(enclosure) * 100
    p = clamp01(poi_mix) * 100
    s = clamp01(sign_density) * 100
    total_w = sum(WEIGHTS.values())
    score = (
        WEIGHTS["green"] / total_w * g
        + WEIGHTS["openness"] / total_w * o
        + WEIGHTS["poi_mix"] / total_w * p
        + WEIGHTS["sign"] / total_w * s
        + WEIGHTS["enclosure"] / total_w * e
    )
    return round(clamp100(score), 1)


def sql_escape(value: Optional[str]) -> str:
    if value is None:
        return "NULL"
    return "'" + str(value).replace("\\", "\\\\").replace("'", "''") + "'"


def point_wkt(lng: float, lat: float) -> str:
    return f"ST_GeomFromText('POINT({lng:.6f} {lat:.6f})')"


def linestring_wkt(coords: List[List[float]]) -> str:
    parts = ", ".join(f"{c[0]:.6f} {c[1]:.6f}" for c in coords)
    return f"ST_GeomFromText('LINESTRING({parts})')"


def haversine_m(a: Tuple[float, float], b: Tuple[float, float]) -> float:
    lng1, lat1 = a
    lng2, lat2 = b
    r = 6371000.0
    p1, p2 = math.radians(lat1), math.radians(lat2)
    dphi = math.radians(lat2 - lat1)
    dlmb = math.radians(lng2 - lng1)
    h = math.sin(dphi / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dlmb / 2) ** 2
    return 2 * r * math.asin(math.sqrt(h))


def line_length_m(coords: List[List[float]]) -> float:
    total = 0.0
    for i in range(1, len(coords)):
        total += haversine_m((coords[i - 1][0], coords[i - 1][1]), (coords[i][0], coords[i][1]))
    return round(total, 1)


def load_geojson_features(path: Path) -> List[Dict[str, Any]]:
    data = json.loads(path.read_text(encoding="utf-8"))
    if data.get("type") == "FeatureCollection":
        return list(data.get("features") or [])
    if data.get("type") == "Feature":
        return [data]
    raise ValueError(f"不支持的 GeoJSON: {path}")


def load_points_csv(path: Path) -> List[Dict[str, Any]]:
    features: List[Dict[str, Any]] = []
    with path.open(encoding="utf-8-sig", newline="") as f:
        reader = csv.DictReader(f)
        for row in reader:
            lng = float(row["lng"])
            lat = float(row["lat"])
            props = {k: v for k, v in row.items() if k not in ("lng", "lat")}
            features.append(
                {
                    "type": "Feature",
                    "geometry": {"type": "Point", "coordinates": [lng, lat]},
                    "properties": props,
                }
            )
    return features


def as_float(props: Dict[str, Any], *keys: str, default: float = 0.0) -> float:
    for key in keys:
        if key in props and props[key] not in (None, ""):
            return float(props[key])
    return default


def as_optional_int(props: Dict[str, Any], *keys: str) -> Optional[int]:
    for key in keys:
        if key in props and props[key] not in (None, ""):
            return int(float(props[key]))
    return None


def as_str(props: Dict[str, Any], *keys: str, default: str = "") -> str:
    for key in keys:
        if key in props and props[key] not in (None, ""):
            return str(props[key])
    return default


def emit_roads(features: Iterable[Dict[str, Any]], start_id: int) -> Tuple[List[str], int]:
    stmts: List[str] = []
    rid = start_id
    for feat in features:
        geom = feat.get("geometry") or {}
        if geom.get("type") != "LineString":
            continue
        coords = geom.get("coordinates") or []
        if len(coords) < 2:
            continue
        props = feat.get("properties") or {}
        name = as_str(props, "name", "road_name", default=f"imported-road-{rid}")
        road_type = as_str(props, "road_type", "highway", default="residential")
        osm_id = as_str(props, "osm_id", "id", default=f"import-{rid}")
        length = as_float(props, "length", default=line_length_m(coords))
        fixed_id = as_optional_int(props, "db_id", "id")
        use_id = fixed_id if fixed_id is not None else rid
        stmts.append(
            "INSERT INTO roads (id, osm_id, name, road_type, geom, length) VALUES "
            f"({use_id}, {sql_escape(osm_id)}, {sql_escape(name)}, {sql_escape(road_type)}, "
            f"{linestring_wkt(coords)}, {length}) "
            "ON DUPLICATE KEY UPDATE name=VALUES(name), road_type=VALUES(road_type), "
            "geom=VALUES(geom), length=VALUES(length);"
        )
        if fixed_id is None:
            rid += 1
        else:
            rid = max(rid, fixed_id + 1)
    return stmts, rid


def emit_pois(features: Iterable[Dict[str, Any]], start_id: int) -> Tuple[List[str], int]:
    stmts: List[str] = []
    pid = start_id
    for feat in features:
        geom = feat.get("geometry") or {}
        if geom.get("type") != "Point":
            continue
        coords = geom.get("coordinates") or []
        if len(coords) < 2:
            continue
        lng, lat = float(coords[0]), float(coords[1])
        props = feat.get("properties") or {}
        name = as_str(props, "name", default=f"POI-{pid}")
        category = as_str(props, "category", default="park")
        sub = as_str(props, "sub_category", "subCategory", default="")
        address = as_str(props, "address", default="")
        fixed_id = as_optional_int(props, "db_id", "id")
        use_id = fixed_id if fixed_id is not None else pid
        stmts.append(
            "INSERT INTO pois (id, name, category, sub_category, address, geom) VALUES "
            f"({use_id}, {sql_escape(name)}, {sql_escape(category)}, {sql_escape(sub or None)}, "
            f"{sql_escape(address or None)}, {point_wkt(lng, lat)}) "
            "ON DUPLICATE KEY UPDATE name=VALUES(name), category=VALUES(category), "
            "sub_category=VALUES(sub_category), address=VALUES(address), geom=VALUES(geom);"
        )
        if fixed_id is None:
            pid += 1
        else:
            pid = max(pid, fixed_id + 1)
    return stmts, pid


def emit_points(features: Iterable[Dict[str, Any]], start_id: int) -> Tuple[List[str], int]:
    stmts: List[str] = []
    sid = start_id
    seq = 1
    for feat in features:
        geom = feat.get("geometry") or {}
        if geom.get("type") != "Point":
            continue
        coords = geom.get("coordinates") or []
        if len(coords) < 2:
            continue
        lng, lat = float(coords[0]), float(coords[1])
        props = feat.get("properties") or {}
        green = as_float(props, "green_ratio", "greenRatio", default=0.25)
        openness = as_float(props, "openness", default=0.45)
        enclosure = as_float(props, "enclosure", default=0.45)
        poi_mix = as_float(props, "poi_mix", "poiMix", default=0.4)
        sign_density = as_float(props, "sign_density", "signDensity", default=0.4)
        if "vitality_score" in props or "vitalityScore" in props:
            vitality = as_float(props, "vitality_score", "vitalityScore")
            if 0 < vitality <= 1:
                vitality *= 100
        else:
            vitality = calc_vitality(green, openness, enclosure, poi_mix, sign_density)
        road_id = as_optional_int(props, "road_id", "roadId")
        fixed_id = as_optional_int(props, "db_id", "id")
        use_id = fixed_id if fixed_id is not None else sid
        road_sql = "NULL" if road_id is None else str(road_id)
        stmts.append(
            "INSERT INTO street_view_points "
            "(id, road_id, seq, geom, green_ratio, openness, enclosure, poi_mix, sign_density, vitality_score, processed_at) "
            f"VALUES ({use_id}, {road_sql}, {seq}, {point_wkt(lng, lat)}, "
            f"{green:.4f}, {openness:.4f}, {enclosure:.4f}, {poi_mix:.4f}, {sign_density:.4f}, "
            f"{vitality:.1f}, NOW()) "
            "ON DUPLICATE KEY UPDATE road_id=VALUES(road_id), seq=VALUES(seq), geom=VALUES(geom), "
            "green_ratio=VALUES(green_ratio), openness=VALUES(openness), enclosure=VALUES(enclosure), "
            "poi_mix=VALUES(poi_mix), sign_density=VALUES(sign_density), "
            "vitality_score=VALUES(vitality_score), processed_at=VALUES(processed_at);"
        )
        seq += 1
        if fixed_id is None:
            sid += 1
        else:
            sid = max(sid, fixed_id + 1)
    return stmts, sid


def main() -> None:
    parser = argparse.ArgumentParser(description="生成城市活力导入 SQL")
    parser.add_argument("--points", help="街景点 GeoJSON 或 CSV（需 lng,lat 列）")
    parser.add_argument("--pois", help="POI GeoJSON")
    parser.add_argument("--roads", help="道路 GeoJSON（LineString）")
    parser.add_argument("--out", required=True, help="输出 SQL 路径")
    parser.add_argument("--db", default="Urban_twin", help="USE 的数据库名")
    parser.add_argument("--start-id", type=int, default=91001, help="自动分配 id 起点（避免与演示 900xx 冲突）")
    args = parser.parse_args()

    stmts: List[str] = [
        f"-- generated by tools/import_vitality/import_vitality.py",
        f"USE {args.db};",
        "",
    ]
    next_id = args.start_id

    if args.roads:
        road_features = load_geojson_features(Path(args.roads))
        road_stmts, next_id = emit_roads(road_features, next_id)
        stmts.append(f"-- roads: {len(road_stmts)}")
        stmts.extend(road_stmts)
        stmts.append("")

    if args.pois:
        poi_features = load_geojson_features(Path(args.pois))
        poi_stmts, next_id = emit_pois(poi_features, next_id)
        stmts.append(f"-- pois: {len(poi_stmts)}")
        stmts.extend(poi_stmts)
        stmts.append("")

    if args.points:
        path = Path(args.points)
        if path.suffix.lower() == ".csv":
            point_features = load_points_csv(path)
        else:
            point_features = load_geojson_features(path)
        point_stmts, next_id = emit_points(point_features, next_id)
        stmts.append(f"-- street_view_points: {len(point_stmts)}")
        stmts.extend(point_stmts)
        stmts.append("")

    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text("\n".join(stmts) + "\n", encoding="utf-8")
    print(f"Wrote {out} (next_id={next_id})")


if __name__ == "__main__":
    main()
