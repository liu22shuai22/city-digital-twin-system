package com.citydt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.citydt.mapper.AdminOperationLogMapper;
import com.citydt.mapper.SysConfigMapper;
import com.citydt.model.dto.SysConfigDto;
import com.citydt.model.dto.UpdateConfigDto;
import com.citydt.model.entity.AdminOperationLog;
import com.citydt.model.entity.SysConfig;
import com.citydt.service.SystemConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SystemConfigServiceImpl implements SystemConfigService {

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
