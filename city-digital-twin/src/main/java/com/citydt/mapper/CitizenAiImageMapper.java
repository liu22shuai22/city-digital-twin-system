package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.entity.CitizenAiImage;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CitizenAiImageMapper extends BaseMapper<CitizenAiImage> {

    @Insert("INSERT INTO citizen_ai_images (user_id, source_photo_id, prompt, enhanced_prompt, image_url, model, mode, created_at) "
            + "VALUES (#{userId}, #{sourcePhotoId}, #{prompt}, #{enhancedPrompt}, #{imageUrl}, #{model}, #{mode}, #{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRecord(CitizenAiImage image);

    @Select("SELECT id, user_id AS userId, source_photo_id AS sourcePhotoId, prompt, enhanced_prompt AS enhancedPrompt, "
            + "image_url AS imageUrl, model, mode, created_at AS createdAt "
            + "FROM citizen_ai_images WHERE user_id = #{userId} ORDER BY created_at DESC LIMIT #{limit}")
    List<CitizenAiImage> selectByUserId(@Param("userId") Long userId, @Param("limit") int limit);
}
