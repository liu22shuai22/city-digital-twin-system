package com.citydt.model.dto;

import lombok.Data;

@Data
public class UserInfoDto {

    private Long id;
    private String username;
    private String nickname;
    private String role;
    private String phone;
    private String avatarUrl;
}
