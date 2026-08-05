package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.dto.PublishedScenarioRow;
import com.citydt.model.entity.ScenarioPublish;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ScenarioPublishMapper extends BaseMapper<ScenarioPublish> {

    @Select("SELECT sp.id, sp.scenario_id AS scenarioId, sp.is_published AS isPublished, " +
            "sp.published_at AS publishedAt, sp.description_for_public AS descriptionForPublic, " +
            "ss.name " +
            "FROM scenario_publish sp " +
            "JOIN simulation_scenarios ss ON sp.scenario_id = ss.id " +
            "WHERE sp.is_published = 1 " +
            "ORDER BY sp.published_at DESC")
    List<PublishedScenarioRow> selectPublishedScenarios();

    @Select("SELECT sp.id, sp.scenario_id AS scenarioId, sp.is_published AS isPublished, " +
            "sp.published_at AS publishedAt, sp.description_for_public AS descriptionForPublic, " +
            "ss.name " +
            "FROM scenario_publish sp " +
            "JOIN simulation_scenarios ss ON sp.scenario_id = ss.id " +
            "WHERE sp.scenario_id = #{scenarioId} AND sp.is_published = 1 LIMIT 1")
    PublishedScenarioRow selectPublishedByScenarioId(@Param("scenarioId") Long scenarioId);

    @Select("<script>" +
            "SELECT scenario_id AS scenarioId FROM scenario_publish " +
            "WHERE is_published = 1 AND scenario_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</script>")
    List<Long> selectPublishedScenarioIds(@Param("ids") List<Long> ids);

    @Select("SELECT ss.name FROM simulation_scenarios ss WHERE ss.id = #{scenarioId}")
    String selectScenarioNameById(@Param("scenarioId") Long scenarioId);

    @Select("SELECT COUNT(*) FROM scenario_publish WHERE scenario_id = #{scenarioId} AND is_published = 1")
    int existsPublishedScenario(@Param("scenarioId") Long scenarioId);
}
