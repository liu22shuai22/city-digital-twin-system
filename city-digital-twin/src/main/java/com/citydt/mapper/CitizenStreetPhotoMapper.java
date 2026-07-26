package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.dto.HotspotAlertDto;
import com.citydt.model.entity.CitizenStreetPhoto;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CitizenStreetPhotoMapper extends BaseMapper<CitizenStreetPhoto> {

    @Update("UPDATE citizen_street_photos SET green_ratio=#{greenRatio}, openness=#{openness}, " +
            "enclosure=#{enclosure}, comfort_score=#{comfortScore}, evaluation=#{evaluation}, " +
            "status=#{status}, processed_at=#{processedAt} WHERE id=#{id}")
    int updateAnalysisResult(@Param("id") Long id,
                             @Param("greenRatio") Float greenRatio,
                             @Param("openness") Float openness,
                             @Param("enclosure") Float enclosure,
                             @Param("comfortScore") Integer comfortScore,
                             @Param("evaluation") String evaluation,
                             @Param("status") String status,
                             @Param("processedAt") java.time.LocalDateTime processedAt);

    @Select("SELECT id, user_id AS userId, user_token AS userToken, lng, lat, ST_AsGeoJSON(geom) AS geometry, " +
            "image_url AS imageUrl, green_ratio AS greenRatio, openness, enclosure, comfort_score AS comfortScore, " +
            "evaluation, status, created_at AS createdAt, processed_at AS processedAt " +
            "FROM citizen_street_photos WHERE id = #{id} AND user_id = #{userId}")
    CitizenStreetPhoto selectByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);

    @Insert("INSERT INTO citizen_street_photos (user_id, user_token, lng, lat, geom, image_url, green_ratio, openness, enclosure, comfort_score, evaluation, status, processed_at) " +
            "VALUES (#{userId}, #{userToken}, #{lng}, #{lat}, ST_GeomFromText(#{geom}), #{imageUrl}, #{greenRatio}, #{openness}, #{enclosure}, #{comfortScore}, #{evaluation}, #{status}, #{processedAt})")
    @org.apache.ibatis.annotations.Options(useGeneratedKeys = true, keyProperty = "id")
    int insertPhotoRecord(CitizenStreetPhoto photo);

    @Insert("INSERT INTO citizen_street_photos (user_id, user_token, lng, lat, geom, image_url, green_ratio, openness, enclosure, comfort_score, evaluation, status, processed_at) " +
            "VALUES (#{userId}, #{userToken}, #{lng}, #{lat}, ST_GeomFromText(#{geomWkt}), #{imageUrl}, #{greenRatio}, #{openness}, #{enclosure}, #{comfortScore}, #{evaluation}, #{status}, #{processedAt})")
    int insertPhoto(@Param("userId") Long userId,
                    @Param("userToken") String userToken,
                    @Param("lng") Double lng,
                    @Param("lat") Double lat,
                    @Param("geomWkt") String geomWkt,
                    @Param("imageUrl") String imageUrl,
                    @Param("greenRatio") Float greenRatio,
                    @Param("openness") Float openness,
                    @Param("enclosure") Float enclosure,
                    @Param("comfortScore") Integer comfortScore,
                    @Param("evaluation") String evaluation,
                    @Param("status") String status,
                    @Param("processedAt") java.time.LocalDateTime processedAt);

    @Select("SELECT id, user_id AS userId, user_token AS userToken, lng, lat, ST_AsGeoJSON(geom) AS geometry, " +
            "image_url AS imageUrl, green_ratio AS greenRatio, openness, enclosure, comfort_score AS comfortScore, " +
            "evaluation, status, created_at AS createdAt, processed_at AS processedAt " +
            "FROM citizen_street_photos ORDER BY created_at DESC LIMIT #{limit}")
    List<CitizenStreetPhoto> selectRecentPhotos(@Param("limit") int limit);

    @Select("SELECT id, user_id AS userId, user_token AS userToken, lng, lat, ST_AsGeoJSON(geom) AS geometry, " +
            "image_url AS imageUrl, green_ratio AS greenRatio, openness, enclosure, comfort_score AS comfortScore, " +
            "evaluation, status, created_at AS createdAt, processed_at AS processedAt " +
            "FROM citizen_street_photos WHERE user_id = #{userId} ORDER BY created_at DESC")
    List<CitizenStreetPhoto> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT c.id AS communityId, c.name AS communityName, " +
            "COUNT(p.id) AS photoCount, AVG(p.comfort_score) AS avgComfortScore " +
            "FROM community_units c " +
            "LEFT JOIN citizen_street_photos p ON ST_Contains(c.geom, p.geom) " +
            "GROUP BY c.id, c.name " +
            "HAVING COUNT(p.id) >= #{minCount}")
    List<HotspotAlertDto> getPhotoStatsByCommunity(@Param("minCount") int minCount);

    @Select("SELECT id, user_id AS userId, lng, lat, " +
            "image_url AS imageUrl, green_ratio AS greenRatio, openness, enclosure, comfort_score AS comfortScore, " +
            "evaluation, status, created_at AS createdAt " +
            "FROM citizen_street_photos " +
            "WHERE lng BETWEEN #{minLng} AND #{maxLng} AND lat BETWEEN #{minLat} AND #{maxLat}")
    List<CitizenStreetPhoto> selectByBounds(@Param("minLng") Double minLng,
                                            @Param("maxLng") Double maxLng,
                                            @Param("minLat") Double minLat,
                                            @Param("maxLat") Double maxLat);
}