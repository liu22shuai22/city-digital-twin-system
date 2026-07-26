package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.entity.SimulationScenario;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SimulationScenarioMapper extends BaseMapper<SimulationScenario> {

    @Select("SELECT id, name, description, is_baseline AS isBaseline, " +
            "created_at AS createdAt, updated_at AS updatedAt " +
            "FROM simulation_scenarios ORDER BY created_at DESC")
    List<SimulationScenario> selectAllScenarios();

    @Select("SELECT id, name, description, is_baseline AS isBaseline, " +
            "created_at AS createdAt, updated_at AS updatedAt " +
            "FROM simulation_scenarios WHERE id = #{id}")
    SimulationScenario selectScenarioById(@Param("id") Long id);
}
