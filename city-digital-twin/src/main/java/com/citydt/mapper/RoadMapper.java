package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.dto.RoadQueryDto;
import com.citydt.model.entity.Road;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RoadMapper extends BaseMapper<Road> {

    @Select("SELECT r.id, r.osm_id AS osmId, r.name, r.road_type AS roadType, " +
            "r.oneway, r.lanes, r.maxspeed, r.width, r.length, " +
            "ST_AsGeoJSON(r.geom) AS geometry " +
            "FROM roads r " +
            "WHERE MBRContains(ST_GeomFromText(CONCAT('POLYGON((', #{minLng}, ' ', #{minLat}, ', ', #{maxLng}, ' ', #{minLat}, ', ', #{maxLng}, ' ', #{maxLat}, ', ', #{minLng}, ' ', #{maxLat}, ', ', #{minLng}, ' ', #{minLat}, '))')), r.geom)")
    List<RoadQueryDto> selectRoadsByBounds(@Param("minLng") Double minLng,
                                           @Param("minLat") Double minLat,
                                           @Param("maxLng") Double maxLng,
                                           @Param("maxLat") Double maxLat);

    @Select("WITH bounds AS ( " +
            "  SELECT ST_TileEnvelope(#{z}, #{x}, #{y}) AS geom " +
            "), " +
            "mvt_geom AS ( " +
            "  SELECT ST_AsMVTGeom(ST_Transform(r.geom, 3857), bounds.geom) AS geom, " +
            "         r.id, r.name, r.road_type, " +
            "         (SELECT vitality_score FROM street_view_points svp WHERE svp.road_id = r.id LIMIT 1) as vitality " +
            "  FROM roads r, bounds " +
            "  WHERE ST_Intersects(r.geom, ST_Transform(bounds.geom, 4326)) " +
            ") " +
            "SELECT ST_AsMVT(mvt_geom.*, 'roads') FROM mvt_geom")
    byte[] selectRoadsMvt(@Param("z") int z, @Param("x") int x, @Param("y") int y);
}
