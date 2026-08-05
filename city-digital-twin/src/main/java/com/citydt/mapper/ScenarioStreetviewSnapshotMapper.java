package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.entity.ScenarioStreetviewSnapshot;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ScenarioStreetviewSnapshotMapper extends BaseMapper<ScenarioStreetviewSnapshot> {

    @Select("SELECT id, scenario_id AS scenarioId, point_id AS pointId, " +
            "ST_AsText(geom) AS geom, green_ratio AS greenRatio, " +
            "openness, enclosure, poi_mix AS poiMix, vitality_score AS vitalityScore " +
            "FROM scenario_streetview_snapshot " +
            "WHERE scenario_id = #{scenarioId}")
    List<ScenarioStreetviewSnapshot> selectSnapshotsByScenarioId(@Param("scenarioId") Long scenarioId);

    @Select("SELECT id, scenario_id AS scenarioId, point_id AS pointId, " +
            "ST_AsText(geom) AS geom, green_ratio AS greenRatio, openness, enclosure, " +
            "poi_mix AS poiMix, vitality_score AS vitalityScore " +
            "FROM scenario_streetview_snapshot " +
            "WHERE scenario_id = #{scenarioId} AND point_id = #{pointId} " +
            "ORDER BY id DESC LIMIT 1")
    ScenarioStreetviewSnapshot selectLatestSnapshot(@Param("scenarioId") Long scenarioId,
                                                    @Param("pointId") Long pointId);

    @Insert("INSERT INTO scenario_streetview_snapshot " +
            "(scenario_id, point_id, geom, green_ratio, openness, enclosure, poi_mix, vitality_score) " +
            "VALUES (#{scenarioId}, #{pointId}, ST_GeomFromText(#{geomWkt}), #{greenRatio}, " +
            "#{openness}, #{enclosure}, #{poiMix}, #{vitalityScore})")
    int insertSnapshot(@Param("scenarioId") Long scenarioId,
                       @Param("pointId") Long pointId,
                       @Param("geomWkt") String geomWkt,
                       @Param("greenRatio") Float greenRatio,
                       @Param("openness") Float openness,
                       @Param("enclosure") Float enclosure,
                       @Param("poiMix") Float poiMix,
                       @Param("vitalityScore") Float vitalityScore);

    @Update("UPDATE scenario_streetview_snapshot SET " +
            "geom = ST_GeomFromText(#{geomWkt}), green_ratio = #{greenRatio}, openness = #{openness}, " +
            "enclosure = #{enclosure}, poi_mix = #{poiMix}, vitality_score = #{vitalityScore} " +
            "WHERE id = #{id}")
    int updateSnapshot(@Param("id") Long id,
                       @Param("geomWkt") String geomWkt,
                       @Param("greenRatio") Float greenRatio,
                       @Param("openness") Float openness,
                       @Param("enclosure") Float enclosure,
                       @Param("poiMix") Float poiMix,
                       @Param("vitalityScore") Float vitalityScore);

    @Select("SELECT AVG(green_ratio) FROM scenario_streetview_snapshot WHERE scenario_id = #{scenarioId}")
    Float avgGreenRatioByScenarioId(@Param("scenarioId") Long scenarioId);
}
