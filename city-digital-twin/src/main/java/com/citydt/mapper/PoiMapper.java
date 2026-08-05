package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.dto.NearbyFacilityDto;
import com.citydt.model.dto.NearbyPoiDto;
import com.citydt.model.entity.Poi;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PoiMapper extends BaseMapper<Poi> {

    @Select("SELECT p.id, p.name, p.category, p.sub_category AS subCategory, p.address, " +
            "ST_Distance_Sphere(p.geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) AS distance " +
            "FROM pois p " +
            "WHERE ST_Distance_Sphere(p.geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) <= #{radius} " +
            "ORDER BY distance ASC")
    List<NearbyPoiDto> selectNearbyPois(@Param("lng") Double lng,
                                        @Param("lat") Double lat,
                                        @Param("radius") Double radius);

    @Select("<script>" +
            "SELECT p.id, p.name, p.category, p.sub_category AS subCategory, p.address, " +
            "ST_Y(p.geom) AS lat, ST_X(p.geom) AS lng, " +
            "ST_Distance_Sphere(p.geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) AS distance " +
            "FROM pois p " +
            "WHERE ST_Distance_Sphere(p.geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) &lt;= #{radius} " +
            "<if test='category != null and category != \"\"'>" +
            "AND p.category = #{category} " +
            "</if>" +
            "ORDER BY distance ASC LIMIT 80" +
            "</script>")
    List<NearbyFacilityDto> selectNearbyFacilities(@Param("lng") Double lng,
                                                   @Param("lat") Double lat,
                                                   @Param("radius") Double radius,
                                                   @Param("category") String category);

    @Select("SELECT DISTINCT category FROM pois WHERE category IS NOT NULL AND category != ''")
    List<String> selectDistinctCategories();

    @Select("SELECT id, name, category, sub_category AS subCategory, address, ST_AsText(geom) AS geometry " +
            "FROM pois " +
            "WHERE category = #{category} " +
            "ORDER BY ST_Distance_Sphere(geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) ASC " +
            "LIMIT 1")
    Poi selectNearestByCategory(@Param("lng") Double lng,
                                @Param("lat") Double lat,
                                @Param("category") String category);

    @Select("SELECT COUNT(*) FROM pois " +
            "WHERE category = #{category} " +
            "AND ST_Distance_Sphere(geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) <= #{radius}")
    int countByCategoryInRange(@Param("lng") Double lng,
                               @Param("lat") Double lat,
                               @Param("category") String category,
                               @Param("radius") Double radius);

    @Select("SELECT COUNT(*) FROM pois " +
            "WHERE ST_Distance_Sphere(geom, ST_GeomFromText(CONCAT('POINT(', #{lng}, ' ', #{lat}, ')'))) <= #{radius}")
    int countInRange(@Param("lng") Double lng,
                     @Param("lat") Double lat,
                     @Param("radius") Double radius);
}
