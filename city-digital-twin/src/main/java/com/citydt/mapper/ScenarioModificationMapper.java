package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.entity.ScenarioModification;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ScenarioModificationMapper extends BaseMapper<ScenarioModification> {

    @Insert("INSERT INTO scenario_modifications (scenario_id, action_type, geom, params, description) " +
            "VALUES (#{scenarioId}, #{actionType}, ST_GeomFromText(#{geomWkt}), #{params}, #{description})")
    int insertModification(@Param("scenarioId") Long scenarioId,
                           @Param("actionType") String actionType,
                           @Param("geomWkt") String geomWkt,
                           @Param("params") String params,
                           @Param("description") String description);
}
