-- ============================================================
-- 大连软件园演示数据（一键导入）
-- 数据库：Urban_twin（或与 application.yml 中库名一致）
-- 用法：
--   mysql -u root -p Urban_twin < city-digital-twin/src/main/resources/sql/demo_data.sql
-- 说明：
--   - 街景采样点 / POI 使用固定 id 90001+，可重复执行（先删后插）
--   - vitality_score 刻度为 0–100（与 H5「≥70 高活力」一致）
--   - 附带演示道路，便于「活力色带」图层有路网可绘
-- ============================================================

USE Urban_twin;

-- 兼容历史库：若仍是 0–1 刻度，一次性升为 0–100
UPDATE street_view_points
SET vitality_score = vitality_score * 100
WHERE vitality_score > 0 AND vitality_score <= 1;

-- 清理旧演示数据（按固定 id）
DELETE FROM street_view_points WHERE id BETWEEN 90001 AND 90099;
DELETE FROM pois WHERE id BETWEEN 90001 AND 90099;
DELETE FROM roads WHERE id BETWEEN 90001 AND 90099;

-- 演示道路（供活力色带 JOIN road_id）
INSERT INTO roads (id, osm_id, name, road_type, geom, length) VALUES
(90001, 'demo-ruanjianyuan-1', '软件园东路', 'residential',
 ST_GeomFromText('LINESTRING(121.5280 38.8895, 121.5305 38.8918, 121.5340 38.8870, 121.5380 38.8810)'), 920),
(90002, 'demo-ruanjianyuan-2', '软件园中路', 'residential',
 ST_GeomFromText('LINESTRING(121.5360 38.8780, 121.5390 38.8840, 121.5410 38.8900, 121.5440 38.8820)'), 1100),
(90003, 'demo-ruanjianyuan-3', '凌水路', 'secondary',
 ST_GeomFromText('LINESTRING(121.5490 38.8850, 121.5520 38.8780, 121.5560 38.8860)'), 980);

-- 街景采样点（500m 内可见活力/绿视率）
INSERT INTO street_view_points (id, road_id, seq, geom, green_ratio, openness, enclosure, poi_mix, sign_density, vitality_score) VALUES
(90001, 90001, 1, ST_GeomFromText('POINT(121.5340 38.8870)'), 0.32, 0.55, 0.40, 0.45, 0.50, 62),
(90002, 90002, 2, ST_GeomFromText('POINT(121.5390 38.8840)'), 0.28, 0.48, 0.45, 0.50, 0.48, 58),
(90003, 90002, 3, ST_GeomFromText('POINT(121.5440 38.8820)'), 0.18, 0.42, 0.55, 0.38, 0.35, 45),
(90004, 90003, 4, ST_GeomFromText('POINT(121.5490 38.8850)'), 0.35, 0.60, 0.35, 0.52, 0.55, 65),
(90005, 90002, 5, ST_GeomFromText('POINT(121.5410 38.8900)'), 0.22, 0.50, 0.48, 0.42, 0.40, 50),
(90006, 90002, 6, ST_GeomFromText('POINT(121.5360 38.8780)'), 0.40, 0.58, 0.32, 0.48, 0.52, 70),
(90007, 90003, 7, ST_GeomFromText('POINT(121.5520 38.8780)'), 0.15, 0.38, 0.58, 0.35, 0.30, 40),
(90008, 90001, 8, ST_GeomFromText('POINT(121.5380 38.8810)'), 0.26, 0.52, 0.42, 0.46, 0.45, 55),
(90009, 90001, 9, ST_GeomFromText('POINT(121.5305 38.8918)'), 0.30, 0.52, 0.42, 0.44, 0.48, 60),
(90010, 90001, 10, ST_GeomFromText('POINT(121.5280 38.8895)'), 0.25, 0.48, 0.46, 0.40, 0.42, 52);

-- 周边 POI（15 分钟生活圈约 1170m 内）
INSERT INTO pois (id, name, category, sub_category, address, geom) VALUES
(90001, '大华锦绣华城', 'park', '居住区', '甘井子区', ST_GeomFromText('POINT(121.5385 38.8865)')),
(90002, '大连理工大学附属高级中学', 'school', '中学', '甘井子区', ST_GeomFromText('POINT(121.5485 38.8835)')),
(90003, '东方圣克拉', 'park', '居住区', '甘井子区', ST_GeomFromText('POINT(121.5325 38.8795)')),
(90004, '凌水社区卫生服务中心', 'hospital', '社区医院', '甘井子区', ST_GeomFromText('POINT(121.5510 38.8800)')),
(90005, '软件园公交站', 'bus_stop', '公交站', '甘井子区', ST_GeomFromText('POINT(121.5290 38.8840)')),
(90006, '万达广场超市', 'supermarket', '超市', '甘井子区', ST_GeomFromText('POINT(121.5560 38.8860)')),
(90007, '凌水河公园', 'park', '城市公园', '甘井子区', ST_GeomFromText('POINT(121.5420 38.8750)')),
(90008, '高新园区健身中心', 'gym', '体育馆', '甘井子区', ST_GeomFromText('POINT(121.5600 38.8785)')),
(90009, '美食街餐饮区', 'restaurant', '餐饮', '甘井子区', ST_GeomFromText('POINT(121.5350 38.8720)')),
(90010, '地铁站凌水', 'metro', '地铁站', '甘井子区', ST_GeomFromText('POINT(121.5650 38.8820)')),
(90011, '大连东软信息学院', 'school', '高校', '甘井子区', ST_GeomFromText('POINT(121.5301 38.8919)')),
(90012, '博远路便利店', 'supermarket', '便利店', '甘井子区', ST_GeomFromText('POINT(121.5320 38.8905)')),
(90013, '凌水派出所', 'police', '派出所', '甘井子区', ST_GeomFromText('POINT(121.5365 38.8845)'));

-- 公众投票演示方案（每次执行会新增；如需幂等可先按名称清理）
DELETE sp FROM scenario_publish sp
INNER JOIN simulation_scenarios s ON sp.scenario_id = s.id
WHERE s.name IN ('【演示】凌水路步行空间提升', '【演示】软件园夜间照明改造');
DELETE FROM simulation_scenarios
WHERE name IN ('【演示】凌水路步行空间提升', '【演示】软件园夜间照明改造');

INSERT INTO simulation_scenarios (name, description, is_baseline) VALUES
('【演示】凌水路步行空间提升', '拓宽人行道、增加绿化与休憩设施，提升步行舒适度。', 0);
SET @scenario1 = LAST_INSERT_ID();
INSERT INTO scenario_publish (scenario_id, is_published, published_at, description_for_public) VALUES
(@scenario1, 1, NOW(), '在凌水路沿线增加树荫与座椅，打造更友好的步行环境，欢迎市民投票。');

INSERT INTO simulation_scenarios (name, description, is_baseline) VALUES
('【演示】软件园夜间照明改造', '增设智能照明与导向标识，改善夜间出行安全。', 0);
SET @scenario2 = LAST_INSERT_ID();
INSERT INTO scenario_publish (scenario_id, is_published, published_at, description_for_public) VALUES
(@scenario2, 1, NOW(), '提升园区周边夜间照明亮度与均匀度，减少暗区。');
