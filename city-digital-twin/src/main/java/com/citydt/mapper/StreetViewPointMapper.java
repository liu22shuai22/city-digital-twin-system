package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.dto.NearestSamplePointDto;
import com.citydt.model.entity.StreetViewPoint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StreetViewPointMapper extends BaseMapper<StreetViewPoint> {

    @Select("SELECT id, road_id AS roadId, seq, ST_AsText(geom) AS geom, " +
            "green_ratio AS greenRatio, openness, enclosure, poi_mix AS poiMix, " +
            "sign_density AS signDensity, vitality_score AS vitalityScore " +
            "FROM street_view_points " +
            "WHERE ST_Distance_Sphere(geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) <= #{radius}")
    List<StreetViewPoint> selectPointsWithinRadius(@Param("lng") Double lng,
                                                   @Param("lat") Double lat,
                                                   @Param("radius") Double radius);

    @Select("SELECT MIN(ST_Distance_Sphere(geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')')))) " +
            "FROM street_view_points")
    Double selectNearestDistanceMeters(@Param("lng") Double lng, @Param("lat") Double lat);

    @Select("SELECT ST_X(geom) AS lng, ST_Y(geom) AS lat, " +
            "ST_Distance_Sphere(geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) AS distanceM " +
            "FROM street_view_points " +
            "ORDER BY distanceM ASC LIMIT 1")
    NearestSamplePointDto selectNearestPoint(@Param("lng") Double lng, @Param("lat") Double lat);

    @Select("SELECT svp.id, svp.road_id AS roadId, r.name as roadName, svp.seq, ST_AsText(svp.geom) AS geom, " +
            "svp.green_ratio AS greenRatio, svp.openness, svp.enclosure, svp.poi_mix AS poiMix, " +
            "svp.sign_density AS signDensity, svp.vitality_score AS vitalityScore, " +
            "ST_X(svp.geom) as lng, ST_Y(svp.geom) as lat, " +
            "ST_Distance_Sphere(svp.geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) AS distanceM " +
            "FROM street_view_points svp " +
            "LEFT JOIN roads r ON svp.road_id = r.id " +
            "WHERE ST_Distance_Sphere(svp.geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) <= #{radius} " +
            "ORDER BY svp.vitality_score DESC")
    List<Map<String, Object>> selectPointsWithRoadInfoWithinRadius(@Param("lng") Double lng,
                                                                   @Param("lat") Double lat,
                                                                   @Param("radius") Double radius);
}
