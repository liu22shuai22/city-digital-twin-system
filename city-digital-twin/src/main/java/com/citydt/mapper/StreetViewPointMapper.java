package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.dto.NearestSamplePointDto;
import com.citydt.model.entity.StreetViewPoint;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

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

    @Select("SELECT ST_X(geom) AS lng, ST_Y(geom) AS lat, " +
            "ST_Distance_Sphere(geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) AS distanceM " +
            "FROM street_view_points " +
            "ORDER BY distanceM ASC LIMIT 1")
    NearestSamplePointDto selectNearestPoint(@Param("lng") Double lng, @Param("lat") Double lat);

    @Select("SELECT id FROM street_view_points " +
            "WHERE ST_Distance_Sphere(geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) <= #{radiusMeters} " +
            "ORDER BY ST_Distance_Sphere(geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) ASC " +
            "LIMIT 1")
    Long selectNearestIdWithinRadius(@Param("lng") Double lng,
                                     @Param("lat") Double lat,
                                     @Param("radiusMeters") Double radiusMeters);

    @Insert("INSERT INTO street_view_points " +
            "(geom, green_ratio, openness, enclosure, poi_mix, sign_density, vitality_score, image_url, processed_at) " +
            "VALUES (ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')')), " +
            "#{greenRatio}, #{openness}, #{enclosure}, #{poiMix}, #{signDensity}, #{vitalityScore}, #{imageUrl}, NOW())")
    int insertCitizenSample(@Param("lng") Double lng,
                            @Param("lat") Double lat,
                            @Param("greenRatio") Float greenRatio,
                            @Param("openness") Float openness,
                            @Param("enclosure") Float enclosure,
                            @Param("poiMix") Float poiMix,
                            @Param("signDensity") Float signDensity,
                            @Param("vitalityScore") Float vitalityScore,
                            @Param("imageUrl") String imageUrl);

    @Update("UPDATE street_view_points SET " +
            "geom = ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')')), " +
            "green_ratio = #{greenRatio}, openness = #{openness}, enclosure = #{enclosure}, " +
            "poi_mix = #{poiMix}, sign_density = #{signDensity}, vitality_score = #{vitalityScore}, " +
            "image_url = COALESCE(#{imageUrl}, image_url), processed_at = NOW() " +
            "WHERE id = #{id}")
    int updateMetricsById(@Param("id") Long id,
                          @Param("lng") Double lng,
                          @Param("lat") Double lat,
                          @Param("greenRatio") Float greenRatio,
                          @Param("openness") Float openness,
                          @Param("enclosure") Float enclosure,
                          @Param("poiMix") Float poiMix,
                          @Param("signDensity") Float signDensity,
                          @Param("vitalityScore") Float vitalityScore,
                          @Param("imageUrl") String imageUrl);

    @Select("SELECT svp.id, " +
            "COALESCE(svp.road_id, (" +
            "  SELECT r2.id FROM roads r2 " +
            "  WHERE r2.name IS NOT NULL AND TRIM(r2.name) <> '' " +
            "    AND ST_Distance_Sphere(svp.geom, r2.geom) <= 200 " +
            "  ORDER BY ST_Distance_Sphere(svp.geom, r2.geom) ASC LIMIT 1" +
            ")) AS roadId, " +
            "COALESCE(NULLIF(TRIM(r.name), ''), (" +
            "  SELECT r2.name FROM roads r2 " +
            "  WHERE r2.name IS NOT NULL AND TRIM(r2.name) <> '' " +
            "    AND ST_Distance_Sphere(svp.geom, r2.geom) <= 200 " +
            "  ORDER BY ST_Distance_Sphere(svp.geom, r2.geom) ASC LIMIT 1" +
            ")) AS roadName, " +
            "svp.seq, ST_AsText(svp.geom) AS geom, " +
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

    @Select("SELECT AVG(green_ratio) FROM street_view_points " +
            "WHERE green_ratio IS NOT NULL AND green_ratio > 0")
    Float avgGreenRatio();
}
