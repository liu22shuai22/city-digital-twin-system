package com.citydt.model.dto;

import lombok.Data;

@Data
public class UserProfileDto {

    private Long userId;
    private String nickname;
    private String avatar;
    private String phone;
    /** ISO-8601 或 yyyy-MM-dd HH:mm:ss */
    private String joinTime;
}
