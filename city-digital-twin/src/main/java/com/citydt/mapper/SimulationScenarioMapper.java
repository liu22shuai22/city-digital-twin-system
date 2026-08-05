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

    @Select("SELECT id FROM simulation_scenarios WHERE is_baseline = 1 ORDER BY id LIMIT 1")
    Long selectBaselineScenarioId();

    @Select("SELECT ss.id, ss.name, ss.description, ss.is_baseline AS isBaseline, " +
            "ss.created_at AS createdAt, ss.updated_at AS updatedAt " +
            "FROM simulation_scenarios ss " +
            "WHERE ss.is_baseline = 0 " +
            "AND NOT EXISTS (" +
            "  SELECT 1 FROM scenario_publish sp " +
            "  WHERE sp.scenario_id = ss.id AND sp.is_published = 1" +
            ") " +
            "ORDER BY ss.created_at DESC")
    List<SimulationScenario> selectUnpublishedScenarios();
}
