package com.citydt.service;

import com.citydt.model.dto.ChangePasswordRequestDto;
import com.citydt.model.dto.LoginRequestDto;
import com.citydt.model.dto.LoginResponseDto;
import com.citydt.model.dto.RegisterRequestDto;
import com.citydt.model.dto.UpdateProfileRequestDto;
import com.citydt.model.dto.UserInfoDto;
import com.citydt.model.dto.UserProfileDto;
import org.springframework.web.multipart.MultipartFile;

public interface AuthService {

    UserInfoDto register(RegisterRequestDto request);

    LoginResponseDto login(LoginRequestDto request);

    LoginResponseDto adminLogin(LoginRequestDto request);

    UserInfoDto getCurrentUser(String authorizationHeader);

    UserProfileDto getUserProfile(Long userId);

    UserInfoDto updateProfile(Long userId, UpdateProfileRequestDto request);

    void changePassword(Long userId, ChangePasswordRequestDto request);

    UserInfoDto updateAvatar(Long userId, MultipartFile file);
}
