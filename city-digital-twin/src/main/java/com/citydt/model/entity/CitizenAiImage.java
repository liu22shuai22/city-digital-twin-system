package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("citizen_ai_images")
public class CitizenAiImage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long sourcePhotoId;

    private String prompt;

    private String enhancedPrompt;

    private String imageUrl;

    private String model;

    /** txt2img / img2img */
    private String mode;

    private LocalDateTime createdAt;
}
