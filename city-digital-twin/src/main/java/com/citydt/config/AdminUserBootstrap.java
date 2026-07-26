package com.citydt.config;

import com.citydt.mapper.UserMapper;
import com.citydt.model.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 开发/演示环境预设管理员：启动时自动写入 users 表，管理端可直接登录。
 */
@Component
public class AdminUserBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminUserBootstrap.class);
    private static final String ADMIN_ROLE = "admin";
    private static final int STATUS_ACTIVE = 1;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Autowired
    private AdminBootstrapProperties adminBootstrapProperties;

    @Autowired
    private UserMapper userMapper;

    @Override
    public void run(ApplicationArguments args) {
        if (!adminBootstrapProperties.isBootstrapEnabled()) {
            return;
        }
        for (AdminBootstrapProperties.PresetAccount preset : adminBootstrapProperties.getAccounts()) {
            if (preset.getUsername() == null || preset.getUsername().isBlank()
                    || preset.getPassword() == null || preset.getPassword().isBlank()) {
                continue;
            }
            String username = preset.getUsername().trim();
            User existing = userMapper.selectByUsername(username);
            if (existing != null) {
                if (!ADMIN_ROLE.equalsIgnoreCase(existing.getRole() != null ? existing.getRole().trim() : "")) {
                    log.warn("预设管理员用户名 {} 已存在但 role 非 admin，请手动执行: UPDATE users SET role='admin' WHERE username='{}'",
                            username, username);
                }
                continue;
            }
            User user = new User();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(preset.getPassword()));
            user.setNickname(preset.getNickname() != null && !preset.getNickname().isBlank()
                    ? preset.getNickname().trim() : username);
            user.setRole(ADMIN_ROLE);
            user.setStatus(STATUS_ACTIVE);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
            userMapper.insert(user);
            log.info("已创建预设管理员账号: {}（请登录后尽快修改密码）", username);
        }
    }
}
