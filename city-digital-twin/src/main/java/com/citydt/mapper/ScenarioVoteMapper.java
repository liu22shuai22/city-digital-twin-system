package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.entity.ScenarioVote;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ScenarioVoteMapper extends BaseMapper<ScenarioVote> {

    @Select("SELECT COUNT(*) FROM scenario_votes WHERE scenario_id = #{scenarioId} AND vote_type = 'agree'")
    int countAgreeByScenarioId(@Param("scenarioId") Long scenarioId);

    @Select("SELECT COUNT(*) FROM scenario_votes WHERE scenario_id = #{scenarioId} AND vote_type = 'disagree'")
    int countDisagreeByScenarioId(@Param("scenarioId") Long scenarioId);

    @Select("SELECT COUNT(*) FROM scenario_votes WHERE scenario_id = #{scenarioId} AND user_token = #{userToken}")
    int existsVoteByUserAndScenario(@Param("scenarioId") Long scenarioId, @Param("userToken") String userToken);

    @Select("SELECT COUNT(*) FROM scenario_votes WHERE scenario_id = #{scenarioId} AND user_id = #{userId}")
    int existsVoteByUserIdAndScenario(@Param("scenarioId") Long scenarioId, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM scenario_votes WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);
}
