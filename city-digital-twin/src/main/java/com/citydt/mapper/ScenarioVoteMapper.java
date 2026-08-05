package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.dto.ScenarioVoteCountRow;
import com.citydt.model.dto.UserScenarioVoteRow;
import com.citydt.model.entity.ScenarioVote;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ScenarioVoteMapper extends BaseMapper<ScenarioVote> {

    @Select("SELECT COUNT(*) FROM scenario_votes WHERE scenario_id = #{scenarioId} AND vote_type = 'agree'")
    int countAgreeByScenarioId(@Param("scenarioId") Long scenarioId);

    @Select("SELECT COUNT(*) FROM scenario_votes WHERE scenario_id = #{scenarioId} AND vote_type = 'disagree'")
    int countDisagreeByScenarioId(@Param("scenarioId") Long scenarioId);

    @Select("SELECT COUNT(*) FROM scenario_votes WHERE scenario_id = #{scenarioId} AND user_id = #{userId}")
    int existsVoteByUserIdAndScenario(@Param("scenarioId") Long scenarioId, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM scenario_votes WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);

    @Select("<script>" +
            "SELECT scenario_id AS scenarioId, " +
            "SUM(CASE WHEN vote_type = 'agree' THEN 1 ELSE 0 END) AS agreeCount, " +
            "SUM(CASE WHEN vote_type = 'disagree' THEN 1 ELSE 0 END) AS disagreeCount " +
            "FROM scenario_votes WHERE scenario_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> " +
            "GROUP BY scenario_id" +
            "</script>")
    List<ScenarioVoteCountRow> countVotesByScenarioIds(@Param("ids") List<Long> ids);

    @Select("<script>" +
            "SELECT scenario_id FROM scenario_votes WHERE user_id = #{userId} AND scenario_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</script>")
    List<Long> selectVotedScenarioIdsByUser(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    @Select("SELECT sv.scenario_id AS scenarioId, ss.name AS scenarioName, " +
            "sv.created_at AS votedAt, " +
            "(SELECT COUNT(*) FROM scenario_votes v WHERE v.scenario_id = sv.scenario_id AND v.vote_type = 'agree') AS agreeCount, " +
            "(SELECT COUNT(*) FROM scenario_votes v WHERE v.scenario_id = sv.scenario_id AND v.vote_type = 'disagree') AS disagreeCount " +
            "FROM scenario_votes sv " +
            "JOIN simulation_scenarios ss ON ss.id = sv.scenario_id " +
            "WHERE sv.user_id = #{userId} " +
            "ORDER BY sv.created_at DESC")
    List<UserScenarioVoteRow> selectVoteHistoryByUserId(@Param("userId") Long userId);
}
