package com.citydt.controller.admin;

import com.citydt.constant.AuthConstants;
import com.citydt.model.dto.LoginRequestDto;
import com.citydt.model.dto.LoginResponseDto;
import com.citydt.model.dto.UserInfoDto;
import com.citydt.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/login")
    public LoginResponseDto login(@Valid @RequestBody LoginRequestDto request) {
        return authService.adminLogin(request);
    }

    @GetMapping("/info")
    public UserInfoDto info(
            @RequestHeader(value = AuthConstants.AUTHORIZATION_HEADER) String authorization) {
        UserInfoDto user = authService.getCurrentUser(authorization);
        if (user.getRole() == null || !"admin".equalsIgnoreCase(user.getRole().trim())) {
            throw new IllegalArgumentException("该账号无管理员权限");
        }
        return user;
    }
}
