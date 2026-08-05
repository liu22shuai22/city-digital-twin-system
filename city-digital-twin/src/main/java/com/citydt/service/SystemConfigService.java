package com.citydt.service;

import com.citydt.model.dto.SysConfigDto;
import com.citydt.model.dto.UpdateConfigDto;
import com.citydt.model.dto.ConfigHistoryDto;

import java.util.List;

public interface SystemConfigService {

    List<SysConfigDto> getAllConfigs();

    SysConfigDto updateConfig(UpdateConfigDto dto, String adminUser);

    List<ConfigHistoryDto> getConfigHistory();

    List<SysConfigDto> resetConfigsToDefaults(String adminUser);
}
