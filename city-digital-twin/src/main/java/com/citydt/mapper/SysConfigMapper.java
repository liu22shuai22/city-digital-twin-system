package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.entity.SysConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.cache.annotation.Cacheable;

import java.util.List;

@Mapper
public interface SysConfigMapper extends BaseMapper<SysConfig> {

    @Select("SELECT config_value FROM sys_config WHERE config_key = #{configKey}")
    @Cacheable(cacheNames = "sysConfig", key = "#configKey")
    String getConfigValue(@Param("configKey") String configKey);

    @Select("SELECT id, config_key AS configKey, config_value AS configValue, " +
            "description, updated_at AS updatedAt FROM sys_config")
    List<SysConfig> selectAllConfigs();
}
