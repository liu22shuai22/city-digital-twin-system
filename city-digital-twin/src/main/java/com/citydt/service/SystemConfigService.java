package com.citydt.service;

import com.citydt.model.dto.SysConfigDto;
import com.citydt.model.dto.UpdateConfigDto;

import java.util.List;

public interface SystemConfigService {

    List<SysConfigDto> getAllConfigs();

    SysConfigDto updateConfig(UpdateConfigDto dto, String adminUser);
}
