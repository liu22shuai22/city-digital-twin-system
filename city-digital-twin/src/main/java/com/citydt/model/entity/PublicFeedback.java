package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("public_feedback")
public class PublicFeedback {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String userToken;

    private Long userId;

    private String geom;

    private String content;

    private String category;

    private String address;

    private String imageUrl;

    private String status;

    private String resultDesc;

    private LocalDateTime createdAt;
}
