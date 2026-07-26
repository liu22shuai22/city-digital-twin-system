package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.dto.BuildingDetailDto;
import com.citydt.model.dto.BuildingQueryDto;
import com.citydt.model.entity.Building;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BuildingMapper extends BaseMapper<Building> {

    @Select("SELECT b.id, b.osm_id AS osmId, b.name, b.building_type AS buildingType, " +
            "b.height, b.floor_count AS floorCount, b.area, " +
            "ST_AsGeoJSON(b.geom) AS geometry " +
            "FROM buildings b " +
            "WHERE MBRContains(ST_GeomFromText(CONCAT('POLYGON((', #{minLng}, ' ', #{minLat}, ', ', #{maxLng}, ' ', #{minLat}, ', ', #{maxLng}, ' ', #{maxLat}, ', ', #{minLng}, ' ', #{maxLat}, ', ', #{minLng}, ' ', #{minLat}, '))')), b.geom)")
    List<BuildingQueryDto> selectBuildingsByBounds(@Param("minLng") Double minLng,
                                                   @Param("minLat") Double minLat,
                                                   @Param("maxLng") Double maxLng,
                                                   @Param("maxLat") Double maxLat);

    @Select("SELECT b.id, b.osm_id AS osmId, b.name, b.building_type AS buildingType, " +
            "b.height, b.floor_count AS floorCount, b.area, " +
            "ST_AsGeoJSON(b.geom) AS geometry, " +
            "b.created_at AS createdAt, b.updated_at AS updatedAt " +
            "FROM buildings b WHERE b.id = #{id}")
    BuildingDetailDto selectBuildingDetailById(@Param("id") Long id);
}
