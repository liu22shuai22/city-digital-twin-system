package com.citydt.mapper;

import com.citydt.model.dto.RoadVitalityDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RoadVitalityMapper {

    @Select("<script>" +
            "SELECT " +
            "    r.id AS road_id, " +
            "    r.name AS road_name, " +
            "    ST_AsGeoJSON(r.geom) AS geometry, " +
            "    COALESCE(AVG(p.vitality_score), 0) AS vitality_score, " +
            "    COALESCE(AVG(p.green_ratio), 0) AS green_ratio " +
            "FROM roads r " +
            "LEFT JOIN street_view_points p ON r.id = p.road_id " +
            "WHERE MBRContains(ST_GeomFromText(" +
            "    CONCAT('POLYGON((', #{minLng}, ' ', #{minLat}, ', ', #{maxLng}, ' ', #{minLat}, ', ', #{maxLng}, ' ', #{maxLat}, ', ', #{minLng}, ' ', #{maxLat}, ', ', #{minLng}, ' ', #{minLat}, '))')), r.geom) " +
            "GROUP BY r.id, r.name, r.geom " +
            "HAVING COALESCE(AVG(p.vitality_score), 0) > 0 OR COUNT(p.id) > 0 " +
            "</script>")
    List<RoadVitalityDto> selectRoadVitalityByBounds(
            @Param("minLng") Double minLng,
            @Param("minLat") Double minLat,
            @Param("maxLng") Double maxLng,
            @Param("maxLat") Double maxLat);
}