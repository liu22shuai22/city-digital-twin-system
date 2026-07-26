package com.citydt.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "app.admin")
public class AdminBootstrapProperties {

    /**
     * 启动时若库中无对应用户名，则创建预设管理员（无需走公众端注册）。
     */
    private boolean bootstrapEnabled = true;

    private List<PresetAccount> accounts = defaultAccounts();

    private static List<PresetAccount> defaultAccounts() {
        List<PresetAccount> list = new ArrayList<>();
        PresetAccount admin = new PresetAccount();
        admin.setUsername("admin");
        admin.setPassword("admin123");
        admin.setNickname("系统管理员");
        list.add(admin);
        return list;
    }

    @Data
    public static class PresetAccount {
        private String username;
        private String password;
        private String nickname;
    }
}
