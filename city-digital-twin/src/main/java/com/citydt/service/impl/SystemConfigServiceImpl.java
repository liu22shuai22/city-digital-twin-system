package com.citydt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.citydt.mapper.AdminOperationLogMapper;
import com.citydt.mapper.SysConfigMapper;
import com.citydt.model.dto.SysConfigDto;
import com.citydt.model.dto.UpdateConfigDto;
import com.citydt.model.dto.ConfigHistoryDto;
import com.citydt.model.entity.AdminOperationLog;
import com.citydt.model.entity.SysConfig;
import com.citydt.service.SystemConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class SystemConfigServiceImpl implements SystemConfigService {

    private static final Pattern CONFIG_UPDATE_DETAILS = Pattern.compile(
            "^Updated (.+?) from (.+?) to (.+)$");
    private static final Map<String, String> DEFAULT_CONFIG_VALUES = defaultConfigValues();

    @Autowired
    private SysConfigMapper configMapper;

    @Autowired
    private AdminOperationLogMapper operationLogMapper;

    @Override
    public List<SysConfigDto> getAllConfigs() {
        List<SysConfig> configs = configMapper.selectAllConfigs();
        return configs.stream().map(this::convertToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = "sysConfig", key = "#dto.configKey")
    public SysConfigDto updateConfig(UpdateConfigDto dto, String adminUser) {
        QueryWrapper<SysConfig> wrapper = new QueryWrapper<>();
        wrapper.eq("config_key", dto.getConfigKey());
        SysConfig config = configMapper.selectOne(wrapper);

        if (config == null) {
            throw new IllegalArgumentException("配置项不存在: " + dto.getConfigKey());
        }

        String oldValue = config.getConfigValue();
        config.setConfigValue(dto.getConfigValue());
        config.setUpdatedAt(LocalDateTime.now());
        configMapper.updateById(config);

        AdminOperationLog log = new AdminOperationLog();
        log.setAdminUser(adminUser);
        log.setOperation("UPDATE_CONFIG");
        log.setTargetType("sys_config");
        log.setTargetId(Long.valueOf(config.getId()));
        log.setDetails("Updated " + dto.getConfigKey() + " from " +
                oldValue + " to " + dto.getConfigValue());
        log.setCreatedAt(LocalDateTime.now());
        operationLogMapper.insert(log);

        return convertToDto(config);
    }

    @Override
    public List<ConfigHistoryDto> getConfigHistory() {
        List<AdminOperationLog> logs = operationLogMapper.selectConfigUpdateLogs();
        List<ConfigHistoryDto> history = new ArrayList<>();
        for (AdminOperationLog log : logs) {
            ConfigHistoryDto item = parseConfigHistory(log);
            if (item != null) {
                history.add(item);
            }
        }
        return history;
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = "sysConfig", allEntries = true)
    public List<SysConfigDto> resetConfigsToDefaults(String adminUser) {
        List<SysConfig> configs = configMapper.selectAllConfigs();
        for (SysConfig config : configs) {
            String defaultValue = DEFAULT_CONFIG_VALUES.get(config.getConfigKey());
            if (defaultValue == null) {
                continue;
            }
            String oldValue = config.getConfigValue();
            if (defaultValue.equals(oldValue)) {
                continue;
            }
            config.setConfigValue(defaultValue);
            config.setUpdatedAt(LocalDateTime.now());
            configMapper.updateById(config);

            AdminOperationLog log = new AdminOperationLog();
            log.setAdminUser(adminUser);
            log.setOperation("UPDATE_CONFIG");
            log.setTargetType("sys_config");
            log.setTargetId(Long.valueOf(config.getId()));
            log.setDetails("Updated " + config.getConfigKey() + " from " +
                    oldValue + " to " + defaultValue);
            log.setCreatedAt(LocalDateTime.now());
            operationLogMapper.insert(log);
        }

        AdminOperationLog resetLog = new AdminOperationLog();
        resetLog.setAdminUser(adminUser);
        resetLog.setOperation("RESET_CONFIG");
        resetLog.setTargetType("sys_config");
        resetLog.setDetails("Reset all known config keys to defaults");
        resetLog.setCreatedAt(LocalDateTime.now());
        operationLogMapper.insert(resetLog);

        return getAllConfigs();
    }

    private ConfigHistoryDto parseConfigHistory(AdminOperationLog log) {
        if (log == null || log.getDetails() == null) {
            return null;
        }
        Matcher matcher = CONFIG_UPDATE_DETAILS.matcher(log.getDetails().trim());
        if (!matcher.matches()) {
            return null;
        }
        ConfigHistoryDto dto = new ConfigHistoryDto();
        dto.setId(log.getId());
        dto.setConfigKey(matcher.group(1));
        dto.setOldValue(matcher.group(2));
        dto.setNewValue(matcher.group(3));
        dto.setModifyBy(log.getAdminUser());
        dto.setModifyTime(log.getCreatedAt());
        return dto;
    }

    private static Map<String, String> defaultConfigValues() {
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put("vitality.weight.green", "0.30");
        defaults.put("vitality.weight.openness", "0.15");
        defaults.put("vitality.weight.poi_mix", "0.20");
        defaults.put("vitality.weight.sign", "0.20");
        defaults.put("vitality.weight.enclosure", "0.15");
        defaults.put("walk.speed", "1.3");
        defaults.put("walk.max_minutes", "15");
        return Map.copyOf(defaults);
    }

    private SysConfigDto convertToDto(SysConfig config) {
        SysConfigDto dto = new SysConfigDto();
        dto.setId(config.getId());
        dto.setConfigKey(config.getConfigKey());
        dto.setConfigValue(config.getConfigValue());
        dto.setDescription(config.getDescription());
        dto.setUpdatedAt(config.getUpdatedAt());
        return dto;
    }
}
