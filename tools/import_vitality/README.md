# 活力数据导入工具

将 GeoJSON / CSV 转为 MySQL UPSERT SQL，写入 `roads`、`pois`、`street_view_points`。

## 快速开始

```bash
python tools/import_vitality/import_vitality.py \
  --roads tools/import_vitality/samples/roads.geojson \
  --pois tools/import_vitality/samples/pois.geojson \
  --points tools/import_vitality/samples/street_points.geojson \
  --out tools/import_vitality/out_import.sql

mysql -u root -p Urban_twin < tools/import_vitality/out_import.sql
```

生成的 `out_import.sql` 已加入 `.gitignore`，请勿提交到版本库。

仅街景点 CSV（需含 `lng,lat` 列，可选指标列）：

```bash
python tools/import_vitality/import_vitality.py \
  --points your_points.csv \
  --out tools/import_vitality/out_points.sql
```

## 字段约定

| 表 | 关键 properties |
|----|----------------|
| roads | `name`, `road_type`, `osm_id`, 可选 `db_id` |
| pois | `name`, `category`, `sub_category`, `address`, 可选 `db_id` |
| street_view_points | `green_ratio` 等 0–1 指标，`road_id`，可选 `vitality_score` / `db_id` |

`samples/` 目录含 2 条道路、2 个 POI、**10 个街景点**（沿路网均匀分布），可直接用于试导入。

- 坐标：**WGS-84**（`[lng, lat]`）
- 未给 `vitality_score` 时，按绿视率 30% + 开敞度 15% + POI 混合 20% + 签到热度 20% + 围合度 15% 计算 **0–100**
- 默认自动 id 从 `91001` 起，避免覆盖演示数据 `900xx`

演示区一键种子仍用：

`city-digital-twin/src/main/resources/sql/demo_data.sql`

## 辽宁省全省数据（MySQL Workbench）

### 推荐：离线种子 SQL（无需联网，已生成）

```bash
python tools/import_vitality/generate_liaoning_seed.py
```

在 **MySQL Workbench** 中：**File → Open SQL Script** → 选择并执行：

`tools/import_vitality/out/sql/liaoning_seed.sql`

覆盖 14 个地级市：沈阳、大连、鞍山、抚顺、本溪、丹东、锦州、营口、阜新、辽阳、盘锦、铁岭、朝阳、葫芦岛。

| 表 | 约数量 | id 段 |
|----|--------|-------|
| roads | 70 | 100001+ |
| pois | 168 | 110001+ |
| street_view_points | 630 | 120001+ |

详细步骤：`tools/import_vitality/out/WORKBENCH导入说明.md`

### 进阶：从 OpenStreetMap 抓取真实路网（需稳定外网）

```bash
python tools/import_vitality/fetch_liaoning.py --city 大连
```

- id 从 `100001` 起，不与演示数据 `900xx` 冲突
- 街景指标为合成值（全省覆盖演示用），非真实街景照片分析
