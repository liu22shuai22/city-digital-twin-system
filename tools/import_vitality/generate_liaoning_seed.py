#!/usr/bin/env python3
"""
离线生成辽宁省 14 个地级市种子数据 SQL（无需联网，供 MySQL Workbench 执行）。

用法：
  python tools/import_vitality/generate_liaoning_seed.py
  python tools/import_vitality/generate_liaoning_seed.py --out tools/import_vitality/out/sql/liaoning_seed.sql
"""

from __future__ import annotations

import argparse
import math
import sys
from pathlib import Path
from typing import Dict, List, Tuple

SCRIPT_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))
from import_vitality import calc_vitality, sql_escape, point_wkt, linestring_wkt  # noqa: E402

# 14 个地级市府坐标 (lng, lat) + 区划名
CITIES: Dict[str, Tuple[float, float, str]] = {
    "沈阳": (123.4328, 41.8057, "沈阳市"),
    "大连": (121.6147, 38.9140, "大连市"),
    "鞍山": (122.9946, 41.1085, "鞍山市"),
    "抚顺": (123.9572, 41.8809, "抚顺市"),
    "本溪": (123.7669, 41.2942, "本溪市"),
    "丹东": (124.3545, 40.1290, "丹东市"),
    "锦州": (121.1270, 41.0950, "锦州市"),
    "营口": (122.2352, 40.6670, "营口市"),
    "阜新": (121.6703, 42.0216, "阜新市"),
    "辽阳": (123.1724, 41.2694, "辽阳市"),
    "盘锦": (122.0696, 41.1199, "盘锦市"),
    "铁岭": (123.8443, 42.2906, "铁岭市"),
    "朝阳": (120.4508, 41.5735, "朝阳市"),
    "葫芦岛": (120.8364, 40.7110, "葫芦岛市"),
}

ROAD_NAMES = ["人民路", "解放路", "中山路", "建设路", "青年大街"]
ROAD_TYPES = ["primary", "secondary", "tertiary", "residential", "residential"]

POI_TEMPLATES = [
    ("{city}市中心医院", "hospital", "综合医院"),
    ("{city}第一中学", "school", "中学"),
    ("{city}市民广场", "park", "城市广场"),
    ("{city}沃尔玛超市", "supermarket", "超市"),
    ("{city}健身中心", "gym", "体育馆"),
    ("{city}美食街", "restaurant", "餐饮"),
    ("{city}火车站公交枢纽", "bus_stop", "公交站"),
    ("{city}地铁1号线站", "metro", "地铁站"),
    ("{city}消防支队", "fire_station", "消防站"),
    ("{city}公安局", "police", "公安"),
    ("{city}师范大学", "school", "高校"),
    ("{city}滨河公园", "park", "滨河公园"),
]

START_ROAD_ID = 100001
START_POI_ID = 110001
START_POINT_ID = 120001


def offset_deg(lng: float, lat: float, d_east_km: float, d_north_km: float) -> Tuple[float, float]:
    """近似偏移（小范围内足够）。"""
    d_lng = d_east_km / (111.0 * math.cos(math.radians(lat)))
    d_lat = d_north_km / 111.0
    return lng + d_lng, lat + d_lat


def pseudo_metrics(lng: float, lat: float) -> Dict[str, float]:
    seed = math.sin(lng * 1000 + lat * 777) * 10000
    base = seed - math.floor(seed)

    def band(offset: float, lo: float, hi: float) -> float:
        v = base + offset
        v = v - math.floor(v)
        return round(lo + v * (hi - lo), 4)

    return {
        "green_ratio": band(0.11, 0.15, 0.42),
        "openness": band(0.23, 0.32, 0.62),
        "enclosure": band(0.37, 0.32, 0.58),
        "poi_mix": band(0.49, 0.28, 0.62),
        "sign_density": band(0.61, 0.22, 0.68),
    }


def make_road_coords(center_lng: float, center_lat: float, idx: int) -> List[List[float]]:
    """以市中心为基准生成 5 条放射状道路。"""
    angle = idx * 72 + 15  # 度
    rad = math.radians(angle)
    length_km = 2.5 + idx * 0.4
    points = []
    for t in range(6):
        frac = t / 5.0
        dist = length_km * frac
        east = dist * math.sin(rad)
        north = dist * math.cos(rad)
        lng, lat = offset_deg(center_lng, center_lat, east, north)
        points.append([lng, lat])
    return points


def make_poi_coords(center_lng: float, center_lat: float, idx: int) -> Tuple[float, float]:
    angle = idx * 30 + 7
    rad = math.radians(angle)
    dist = 0.8 + (idx % 4) * 0.35
    return offset_deg(center_lng, center_lat, dist * math.sin(rad), dist * math.cos(rad))


def line_length_m(coords: List[List[float]]) -> float:
    total = 0.0
    for i in range(1, len(coords)):
        lng1, lat1 = coords[i - 1]
        lng2, lat2 = coords[i]
        r = 6371000.0
        p1, p2 = math.radians(lat1), math.radians(lat2)
        dphi = math.radians(lat2 - lat1)
        dlmb = math.radians(lng2 - lng1)
        h = math.sin(dphi / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dlmb / 2) ** 2
        total += 2 * r * math.asin(math.sqrt(h))
    return round(total, 1)


def interpolate_points(coords: List[List[float]], step_km: float = 0.4) -> List[Tuple[float, float]]:
    if len(coords) < 2:
        return [(coords[0][0], coords[0][1])] if coords else []
    samples = []
    carry = 0.0
    for i in range(1, len(coords)):
        lng1, lat1 = coords[i - 1]
        lng2, lat2 = coords[i]
        seg = line_length_m([[lng1, lat1], [lng2, lat2]])
        if seg < 1:
            continue
        step_m = step_km * 1000
        t = (step_m - carry) / seg if carry > 0 else 0.0
        while t <= 1.0:
            samples.append((lng1 + t * (lng2 - lng1), lat1 + t * (lat2 - lat1)))
            t += step_m / seg
        carry = (carry + seg) % step_m
    return samples


def generate_sql() -> str:
    lines = [
        "-- ============================================================",
        "-- 辽宁省 14 个地级市种子数据（离线生成，MySQL Workbench 执行）",
        "-- 表：roads / pois / street_view_points",
        "-- id 段：道路 100001+ / POI 110001+ / 街景点 120001+",
        "-- 用法：Workbench → File → Open SQL Script → Execute",
        "-- ============================================================",
        "",
        "USE Urban_twin;",
        "",
        "-- 清除旧导入（可重复执行）",
        "DELETE FROM street_view_points WHERE id >= 120001;",
        "DELETE FROM pois WHERE id >= 110001;",
        "DELETE FROM roads WHERE id >= 100001;",
        "",
    ]

    road_id = START_ROAD_ID
    poi_id = START_POI_ID
    point_id = START_POINT_ID
    seq = 1
    city_roads: Dict[str, List[int]] = {}

    # 道路
    lines.append("-- ========== 道路 ==========")
    for city, (clng, clat, district) in CITIES.items():
        city_roads[city] = []
        for i, (rname, rtype) in enumerate(zip(ROAD_NAMES, ROAD_TYPES)):
            coords = make_road_coords(clng, clat, i)
            length = line_length_m(coords)
            full_name = f"{city}{rname}"
            osm_id = f"ln-{city}-{i + 1}"
            city_roads[city].append(road_id)
            lines.append(
                "INSERT INTO roads (id, osm_id, name, road_type, geom, length) VALUES "
                f"({road_id}, {sql_escape(osm_id)}, {sql_escape(full_name)}, {sql_escape(rtype)}, "
                f"{linestring_wkt(coords)}, {length}) "
                "ON DUPLICATE KEY UPDATE name=VALUES(name), road_type=VALUES(road_type), "
                "geom=VALUES(geom), length=VALUES(length);"
            )
            road_id += 1
    lines.append("")

    # POI
    lines.append("-- ========== POI ==========")
    for city, (clng, clat, district) in CITIES.items():
        for i, (name_tpl, cat, sub) in enumerate(POI_TEMPLATES):
            lng, lat = make_poi_coords(clng, clat, i)
            name = name_tpl.format(city=city)
            lines.append(
                "INSERT INTO pois (id, name, category, sub_category, address, geom) VALUES "
                f"({poi_id}, {sql_escape(name)}, {sql_escape(cat)}, {sql_escape(sub)}, "
                f"{sql_escape(district)}, {point_wkt(lng, lat)}) "
                "ON DUPLICATE KEY UPDATE name=VALUES(name), category=VALUES(category), "
                "sub_category=VALUES(sub_category), address=VALUES(address), geom=VALUES(geom);"
            )
            poi_id += 1
    lines.append("")

    # 街景采样点
    lines.append("-- ========== 街景采样点 ==========")
    for city, (clng, clat, _) in CITIES.items():
        for rid in city_roads[city]:
            idx = rid - START_ROAD_ID
            coords = make_road_coords(clng, clat, idx % 5)
            for lng, lat in interpolate_points(coords):
                m = pseudo_metrics(lng, lat)
                vitality = calc_vitality(
                    m["green_ratio"], m["openness"], m["enclosure"],
                    m["poi_mix"], m["sign_density"],
                )
                lines.append(
                    "INSERT INTO street_view_points "
                    "(id, road_id, seq, geom, green_ratio, openness, enclosure, poi_mix, sign_density, vitality_score, processed_at) "
                    f"VALUES ({point_id}, {rid}, {seq}, {point_wkt(lng, lat)}, "
                    f"{m['green_ratio']:.4f}, {m['openness']:.4f}, {m['enclosure']:.4f}, "
                    f"{m['poi_mix']:.4f}, {m['sign_density']:.4f}, {vitality:.1f}, NOW()) "
                    "ON DUPLICATE KEY UPDATE road_id=VALUES(road_id), seq=VALUES(seq), geom=VALUES(geom), "
                    "green_ratio=VALUES(green_ratio), openness=VALUES(openness), "
                    "enclosure=VALUES(enclosure), poi_mix=VALUES(poi_mix), "
                    "sign_density=VALUES(sign_density), vitality_score=VALUES(vitality_score), "
                    "processed_at=VALUES(processed_at);"
                )
                point_id += 1
                seq += 1
    lines.append("")

    # 导入日志
    n_roads = road_id - START_ROAD_ID
    n_pois = poi_id - START_POI_ID
    n_points = point_id - START_POINT_ID
    lines.extend([
        "-- ========== 导入日志 ==========",
        "INSERT INTO data_import_log (table_name, source_desc, record_count, status) VALUES",
        f"('roads', '辽宁省14市种子数据', {n_roads}, 'success'),",
        f"('pois', '辽宁省14市种子数据', {n_pois}, 'success'),",
        f"('street_view_points', '辽宁省14市种子数据', {n_points}, 'success');",
        "",
        f"-- 合计：道路 {n_roads} 条，POI {n_pois} 个，街景点 {n_points} 个",
    ])
    return "\n".join(lines) + "\n"


def main() -> None:
    parser = argparse.ArgumentParser(description="离线生成辽宁省 Workbench SQL")
    default_out = SCRIPT_DIR / "out" / "sql" / "liaoning_seed.sql"
    parser.add_argument("--out", default=str(default_out), help="输出 SQL 路径")
    args = parser.parse_args()

    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    sql = generate_sql()
    out.write_text(sql, encoding="utf-8")
    print(f"已生成: {out}")
    print(f"行数: {len(sql.splitlines())}")
    print("请在 MySQL Workbench 中：File → Open SQL Script → Execute")


if __name__ == "__main__":
    main()
