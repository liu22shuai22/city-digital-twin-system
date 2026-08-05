package com.citydt.service;

import com.citydt.model.dto.*;

import java.util.List;

public interface PublicService {

    FeedbackResultDto submitFeedback(PublicFeedbackDto dto, Long userId);

    List<PublicScenarioDto> getPublishedScenarios(Long userId);

    VoteResultDto submitVote(VoteDto dto, Long userId);

    LifeCircleDto getLifeCircleAround(Double lng, Double lat, String category);

    List<MyFeedbackItemDto> getMyFeedbacks(Long userId);

    PublicFeedbackDetailDto getFeedbackDetail(Long id, Long userId);

    PublicScenarioDetailDto getScenarioDetail(Long scenarioId, Long userId);

    UserStatsDto getUserStats(Long userId);

    List<PublicScenarioDto> getUpcomingScenarios();

    List<PublicScenarioDto> getHistoryVotes(Long userId);
}
