package com.citydt.model.dto;

import lombok.Data;

@Data
public class LoginResponseDto {

    private String token;
    private Long id;
    private String nickname;
    private String role;
}
