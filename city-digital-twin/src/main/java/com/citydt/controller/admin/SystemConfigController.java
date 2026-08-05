package com.citydt.controller.admin;

import com.citydt.constant.AuthConstants;
import com.citydt.model.dto.ConfigHistoryDto;
import com.citydt.model.dto.SysConfigDto;
import com.citydt.model.dto.UpdateConfigDto;
import com.citydt.service.SystemConfigService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@Validated
@RequestMapping("/api/admin/config")
public class SystemConfigController {

    @Autowired
    private SystemConfigService systemConfigService;

    /**
     * 权限标识：admin:config:list（预留，暂不校验）
     */
    @GetMapping
    public List<SysConfigDto> getAllConfigs() {
        return systemConfigService.getAllConfigs();
    }

    /**
     * 权限标识：admin:config:update（预留，暂不校验）
     */
    @PutMapping
    public SysConfigDto updateConfig(@Valid @RequestBody UpdateConfigDto dto,
                                     @RequestAttribute(AuthConstants.REQUEST_ADMIN_USERNAME) String adminUser) {
        return systemConfigService.updateConfig(dto, Objects.requireNonNullElse(adminUser, "admin"));
    }

    @GetMapping("/history")
    public List<ConfigHistoryDto> getConfigHistory() {
        return systemConfigService.getConfigHistory();
    }

    @PostMapping("/reset")
    public List<SysConfigDto> resetConfigs(
            @RequestAttribute(AuthConstants.REQUEST_ADMIN_USERNAME) String adminUser) {
        return systemConfigService.resetConfigsToDefaults(Objects.requireNonNullElse(adminUser, "admin"));
    }
}
