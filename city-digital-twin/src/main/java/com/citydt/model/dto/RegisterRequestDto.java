package com.citydt.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequestDto {

    @NotBlank(message = "username 不能为空")
    @Size(min = 3, max = 50, message = "username 长度为 3-50 个字符")
    private String username;

    @NotBlank(message = "password 不能为空")
    @Size(min = 6, max = 100, message = "password 长度为 6-100 个字符")
    private String password;

    @NotBlank(message = "nickname 不能为空")
    @Size(max = 100, message = "nickname 最多 100 个字符")
    private String nickname;
}
