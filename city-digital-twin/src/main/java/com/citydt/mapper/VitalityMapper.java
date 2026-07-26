package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.dto.StreetViewPointDto;
import com.citydt.model.dto.VitalityMapDto;
import com.citydt.model.entity.StreetViewPoint;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface VitalityMapper extends BaseMapper<StreetViewPoint> {

    @Select("SELECT id, road_id AS roadId, seq, geom, green_ratio AS greenRatio, " +
            "openness, enclosure, poi_mix AS poiMix, sign_density AS signDensity, " +
            "vitality_score AS vitalityScore, image_url AS imageUrl, heading " +
            "FROM street_view_points " +
            "WHERE MBRContains(ST_GeomFromText(#{bboxWkt}), geom)")
    List<StreetViewPointDto> selectByBbox(@Param("bboxWkt") String bboxWkt);

    @Select("SELECT road_id AS roadId, AVG(vitality_score) AS vitalityScore, AVG(green_ratio) AS greenRatio " +
            "FROM street_view_points " +
            "WHERE vitality_score IS NOT NULL AND vitality_score > 0 " +
            "AND MBRContains(ST_GeomFromText(#{bboxWkt}), geom) " +
            "GROUP BY road_id")
    List<VitalityMapDto> selectVitalityByBbox(@Param("bboxWkt") String bboxWkt);

    @Select("SELECT road_id AS roadId, AVG(vitality_score) AS vitalityScore, AVG(green_ratio) AS greenRatio " +
            "FROM road_vitality_view " +
            "WHERE MBRContains(ST_GeomFromText(#{bboxWkt}), geom) " +
            "GROUP BY road_id")
    List<VitalityMapDto> selectVitalityFromView(@Param("bboxWkt") String bboxWkt);

    @Update("UPDATE street_view_points SET vitality_score = #{score}, processed_at = NOW() WHERE id = #{id}")
    int updateVitalityScore(@Param("id") Long id, @Param("score") Float score);
}
