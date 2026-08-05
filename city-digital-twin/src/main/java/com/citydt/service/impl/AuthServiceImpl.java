package com.citydt.service.impl;

import com.citydt.exception.UnauthorizedException;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.citydt.mapper.UserMapper;
import com.citydt.model.dto.ChangePasswordRequestDto;
import com.citydt.model.dto.LoginRequestDto;
import com.citydt.model.dto.LoginResponseDto;
import com.citydt.model.dto.RegisterRequestDto;
import com.citydt.model.dto.UpdateProfileRequestDto;
import com.citydt.model.dto.UserInfoDto;
import com.citydt.model.entity.User;
import com.citydt.model.dto.UploadResultDto;
import com.citydt.model.dto.UserProfileDto;
import com.citydt.service.AuthService;
import com.citydt.service.FileStorageService;
import com.citydt.service.LogService;
import com.citydt.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String DEFAULT_ROLE = "citizen";
    private static final int STATUS_ACTIVE = 1;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private LogService logService;

    @Override
    @Transactional
    public UserInfoDto register(RegisterRequestDto request) {
        User existing = userMapper.selectByUsername(request.getUsername().trim());
        if (existing != null) {
            throw new IllegalArgumentException("用户名已存在");
        }

        User user = new User();
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname().trim());
        user.setRole(DEFAULT_ROLE);
        user.setStatus(STATUS_ACTIVE);

        userMapper.insert(user);
        return toUserInfo(user);
    }

    @Override
    public LoginResponseDto login(LoginRequestDto request) {
        return buildLoginResponse(authenticateUser(request));
    }

    @Override
    public LoginResponseDto adminLogin(LoginRequestDto request) {
        User user = authenticateUser(request);
        if (user.getRole() == null || !"admin".equalsIgnoreCase(user.getRole().trim())) {
            throw new IllegalArgumentException("该账号无管理员权限");
        }
        
        logService.logOperation(user.getUsername(), "ADMIN_LOGIN", "user", user.getId(), 
                "管理员登录成功");
        
        return buildLoginResponse(user);
    }

    private User authenticateUser(LoginRequestDto request) {
        User user = userMapper.selectByUsername(request.getUsername().trim());
        if (user == null) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != STATUS_ACTIVE) {
            throw new IllegalArgumentException("账号已被禁用");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        return user;
    }

    private LoginResponseDto buildLoginResponse(User user) {
        LoginResponseDto response = new LoginResponseDto();
        response.setToken(jwtUtil.generateToken(user.getId()));
        response.setId(user.getId());
        response.setNickname(user.getNickname());
        response.setRole(user.getRole());
        return response;
    }

    @Override
    public UserInfoDto getCurrentUser(String authorizationHeader) {
        String token = jwtUtil.extractTokenFromHeader(authorizationHeader);
        Long userId = jwtUtil.parseUserId(token);
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new UnauthorizedException("用户不存在");
        }
        if (user.getStatus() == null || user.getStatus() != STATUS_ACTIVE) {
            throw new UnauthorizedException("账号已被禁用");
        }
        return toUserInfo(user);
    }

    @Override
    public UserProfileDto getUserProfile(Long userId) {
        User user = requireActiveUser(userId);
        UserProfileDto dto = new UserProfileDto();
        dto.setUserId(user.getId());
        dto.setNickname(user.getNickname());
        dto.setAvatar(user.getAvatarUrl());
        dto.setPhone(user.getPhone());
        if (user.getCreatedAt() != null) {
            dto.setJoinTime(user.getCreatedAt().toString());
        }
        return dto;
    }

    @Override
    @Transactional
    public UserInfoDto updateProfile(Long userId, UpdateProfileRequestDto request) {
        User user = requireActiveUser(userId);
        user.setNickname(request.getNickname().trim());
        String phone = request.getPhone();
        user.setPhone(phone == null || phone.isBlank() ? null : phone.trim());
        userMapper.updateById(user);
        return toUserInfo(userMapper.selectById(userId));
    }

    @Override
    @Transactional
    public UserInfoDto updateAvatar(Long userId, MultipartFile file) {
        requireActiveUser(userId);
        UploadResultDto uploaded = fileStorageService.storeAvatarImage(file);
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getAvatarUrl, uploaded.getUrl()));
        return toUserInfo(userMapper.selectById(userId));
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequestDto request) {
        User user = requireActiveUser(userId);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new IllegalArgumentException("当前密码不正确");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new IllegalArgumentException("新密码不能与当前密码相同");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(user);
    }

    private User requireActiveUser(Long userId) {
        if (userId == null) {
            throw new UnauthorizedException("未登录");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new UnauthorizedException("用户不存在");
        }
        if (user.getStatus() == null || user.getStatus() != STATUS_ACTIVE) {
            throw new UnauthorizedException("账号已被禁用");
        }
        return user;
    }

    private UserInfoDto toUserInfo(User user) {
        UserInfoDto dto = new UserInfoDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setNickname(user.getNickname());
        dto.setRole(user.getRole());
        dto.setPhone(user.getPhone());
        dto.setAvatarUrl(user.getAvatarUrl());
        return dto;
    }
}
