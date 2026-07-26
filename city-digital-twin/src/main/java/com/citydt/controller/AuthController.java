package com.citydt.controller;

import com.citydt.constant.AuthConstants;
import com.citydt.model.dto.LoginRequestDto;
import com.citydt.model.dto.LoginResponseDto;
import com.citydt.model.dto.RegisterRequestDto;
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
@RequestMapping("/api/public/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public UserInfoDto register(@Valid @RequestBody RegisterRequestDto request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public LoginResponseDto login(@Valid @RequestBody LoginRequestDto request) {
        return authService.login(request);
    }

    @GetMapping("/info")
    public UserInfoDto getCurrentUser(
            @RequestHeader(value = AuthConstants.AUTHORIZATION_HEADER) String authorization) {
        return authService.getCurrentUser(authorization);
    }
}
