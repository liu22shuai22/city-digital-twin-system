package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.citydt.model.entity.PublicFeedback;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PublicFeedbackMapper extends BaseMapper<PublicFeedback> {

    @Insert("INSERT INTO public_feedback (user_id, user_token, geom, content, category, address, image_url, status) " +
            "VALUES (#{userId}, #{userToken}, ST_GeomFromText(#{geomWkt}), #{content}, #{category}, #{address}, #{imageUrl}, #{status})")
    int insertFeedback(@Param("userId") Long userId,
                       @Param("userToken") String userToken,
                       @Param("geomWkt") String geomWkt,
                       @Param("content") String content,
                       @Param("category") String category,
                       @Param("address") String address,
                       @Param("imageUrl") String imageUrl,
                       @Param("status") String status);

    @Select("SELECT COUNT(*) FROM public_feedback WHERE user_token = #{userToken}")
    int countByUserToken(@Param("userToken") String userToken);

    @Select("<script>" +
            "SELECT id, user_token AS userToken, ST_AsGeoJSON(geom) AS geometry, content, " +
            "category, address, image_url AS imageUrl, status, result_desc AS resultDesc, created_at AS createdAt " +
            "FROM public_feedback " +
            "<where>" +
            "<if test='status != null and status != \"\"'>" +
            "AND status = #{status} " +
            "</if>" +
            "</where>" +
            "ORDER BY created_at DESC" +
            "</script>")
    IPage<PublicFeedback> selectFeedbacksByStatus(Page<?> page, @Param("status") String status);

    @Select("SELECT id, user_id AS userId, user_token AS userToken, content, category, address, image_url AS imageUrl, " +
            "status, result_desc AS resultDesc, created_at AS createdAt FROM public_feedback WHERE user_id = #{userId} ORDER BY created_at DESC")
    List<PublicFeedback> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM public_feedback WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);

    @Select("SELECT id, user_id AS userId, user_token AS userToken, content, category, address, image_url AS imageUrl, " +
            "status, result_desc AS resultDesc, created_at AS createdAt FROM public_feedback WHERE id = #{id} AND user_id = #{userId} LIMIT 1")
    PublicFeedback selectByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
