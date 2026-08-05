package com.citydt.service.impl;

import com.citydt.mapper.PoiMapper;
import com.citydt.mapper.PublicFeedbackMapper;
import com.citydt.mapper.ScenarioPublishMapper;
import com.citydt.mapper.ScenarioStreetviewSnapshotMapper;
import com.citydt.mapper.ScenarioVoteMapper;
import com.citydt.mapper.SimulationScenarioMapper;
import com.citydt.mapper.StreetViewPointMapper;
import com.citydt.mapper.UserMapper;
import com.citydt.model.dto.*;
import com.citydt.model.entity.PublicFeedback;
import com.citydt.model.entity.ScenarioVote;
import com.citydt.model.entity.SimulationScenario;
import com.citydt.service.PublicService;
import com.citydt.util.FacilityTypeSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.time.format.DateTimeFormatter;

@Service
public class PublicServiceImpl implements PublicService {

    private static final double LIFE_CIRCLE_RADIUS_METERS = 1170.0;

    @Autowired
    private StreetViewPointMapper streetViewPointMapper;

    @Autowired
    private PoiMapper poiMapper;

    @Autowired
    private PublicFeedbackMapper feedbackMapper;

    @Autowired
    private ScenarioPublishMapper publishMapper;

    @Autowired
    private ScenarioVoteMapper voteMapper;

    @Autowired
    private ScenarioStreetviewSnapshotMapper snapshotMapper;

    @Autowired
    private SimulationScenarioMapper simulationScenarioMapper;

    @Autowired
    private UserMapper userMapper;

    private static final DateTimeFormatter HISTORY_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    @Transactional
    public FeedbackResultDto submitFeedback(PublicFeedbackDto dto, Long userId) {
        PublicFeedback feedback = new PublicFeedback();
        feedback.setUserId(userId);
        feedback.setUserToken(userId != null ? String.valueOf(userId) : null);
        feedback.setGeom("POINT(" + dto.getLng() + " " + dto.getLat() + ")");
        feedback.setContent(dto.getContent());
        feedback.setCategory(dto.getCategory());
        feedback.setAddress(dto.getAddress());
        feedback.setImageUrl(dto.getImageUrl());
        feedback.setStatus("open");

        int result = feedbackMapper.insertFeedback(feedback);

        FeedbackResultDto resultDto = new FeedbackResultDto();
        if (result > 0) {
            resultDto.setSuccess(true);
            resultDto.setMessage("感谢您的反馈！");
            resultDto.setFeedbackId(feedback.getId());
        } else {
            resultDto.setSuccess(false);
            resultDto.setMessage("提交失败，请重试");
        }
        return resultDto;
    }

    @Override
    public List<PublicScenarioDto> getPublishedScenarios(Long userId) {
        List<PublishedScenarioRow> rows = publishMapper.selectPublishedScenarios();
        if (rows.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> scenarioIds = rows.stream()
                .map(PublishedScenarioRow::getScenarioId)
                .collect(Collectors.toList());

        Map<Long, ScenarioVoteCountRow> voteCountMap = new HashMap<>();
        for (ScenarioVoteCountRow countRow : voteMapper.countVotesByScenarioIds(scenarioIds)) {
            voteCountMap.put(countRow.getScenarioId(), countRow);
        }

        Set<Long> votedScenarioIds = new HashSet<>();
        if (userId != null) {
            votedScenarioIds.addAll(voteMapper.selectVotedScenarioIdsByUser(userId, scenarioIds));
        }

        List<PublicScenarioDto> dtos = new ArrayList<>();
        for (PublishedScenarioRow row : rows) {
            PublicScenarioDto scenarioDto = new PublicScenarioDto();
            scenarioDto.setId(row.getScenarioId());
            scenarioDto.setName(row.getName());
            scenarioDto.setDescription(row.getDescriptionForPublic());
            scenarioDto.setPublishedAt(row.getPublishedAt() != null ?
                    row.getPublishedAt().toString() : "");

            ScenarioVoteCountRow counts = voteCountMap.get(row.getScenarioId());
            int agreeCount = counts != null && counts.getAgreeCount() != null ? counts.getAgreeCount() : 0;
            int disagreeCount = counts != null && counts.getDisagreeCount() != null ? counts.getDisagreeCount() : 0;
            scenarioDto.setTotalVoteCount(agreeCount + disagreeCount);
            scenarioDto.setAgreeCount(agreeCount);
            scenarioDto.setDisagreeCount(disagreeCount);
            scenarioDto.setHasVoted(userId != null && votedScenarioIds.contains(row.getScenarioId()));

            dtos.add(scenarioDto);
        }

        return dtos;
    }

    @Override
    @Transactional
    public VoteResultDto submitVote(VoteDto dto, Long userId) {
        String voteType = normalizeVoteType(dto.getVoteType());
        if (publishMapper.existsPublishedScenario(dto.getScenarioId()) == 0) {
            throw new IllegalArgumentException("该方案未发布到公众端，暂不可投票");
        }
        int existing = voteMapper.existsVoteByUserIdAndScenario(dto.getScenarioId(), userId);

        VoteResultDto resultDto = new VoteResultDto();
        if (existing > 0) {
            resultDto.setSuccess(false);
            resultDto.setMessage("您已经投过票了");
            return resultDto;
        }

        ScenarioVote vote = new ScenarioVote();
        vote.setScenarioId(dto.getScenarioId());
        vote.setUserId(userId);
        vote.setUserToken(userId != null ? String.valueOf(userId) : null);
        vote.setVoteType(voteType);
        vote.setComment(dto.getComment());

        int result = voteMapper.insert(vote);

        if (result > 0) {
            resultDto.setSuccess(true);
            resultDto.setMessage("投票成功！感谢您的参与。");
            resultDto.setVoteType(voteType);
        } else {
            resultDto.setSuccess(false);
            resultDto.setMessage("投票失败，请重试");
        }
        return resultDto;
    }

    @Override
    public LifeCircleDto getLifeCircleAround(Double lng, Double lat, String category) {
        LifeCircleDto dto = new LifeCircleDto();
        dto.setCenterLng(lng);
        dto.setCenterLat(lat);
        dto.setWalkRadiusMeters((int) LIFE_CIRCLE_RADIUS_METERS);

        String categoryFilter = mapFacilityCategory(category);
        List<NearbyFacilityDto> facilities = poiMapper.selectNearbyFacilities(
                lng, lat, LIFE_CIRCLE_RADIUS_METERS, categoryFilter);
        for (NearbyFacilityDto facility : facilities) {
            facility.setCategoryLabel(getCategoryDescription(facility.getCategory()));
            if (facility.getDistance() != null) {
                facility.setDistance((double) Math.round(facility.getDistance()));
            }
        }
        dto.setFacilities(facilities);
        return dto;
    }

    @Override
    public List<MyFeedbackItemDto> getMyFeedbacks(Long userId) {
        List<PublicFeedback> list = feedbackMapper.selectByUserId(userId);
        List<MyFeedbackItemDto> dtos = new ArrayList<>();
        for (PublicFeedback item : list) {
            MyFeedbackItemDto dto = new MyFeedbackItemDto();
            dto.setId(item.getId());
            dto.setType(mapFeedbackCategory(item.getCategory()));
            dto.setStatus(item.getStatus());
            dto.setStatusLabel(mapFeedbackStatus(item.getStatus()));
            dto.setContent(item.getContent());
            dto.setTime(item.getCreatedAt() != null ? item.getCreatedAt().toString() : "");
            dto.setImageUrl(item.getImageUrl());
            dto.setAddress(item.getAddress());
            dto.setAdminReply(item.getResultDesc());
            dtos.add(dto);
        }
        return dtos;
    }

    @Override
    public PublicFeedbackDetailDto getFeedbackDetail(Long id, Long userId) {
        PublicFeedback item = feedbackMapper.selectByIdAndUserId(id, userId);
        if (item == null) {
            throw new IllegalArgumentException("反馈不存在或无权查看");
        }
        PublicFeedbackDetailDto dto = new PublicFeedbackDetailDto();
        dto.setId(item.getId());
        dto.setType(mapFeedbackCategory(item.getCategory()));
        dto.setStatus(item.getStatus());
        dto.setStatusLabel(mapFeedbackStatus(item.getStatus()));
        dto.setContent(item.getContent());
        dto.setTime(item.getCreatedAt() != null ? item.getCreatedAt().toString() : "");
        dto.setImageUrl(item.getImageUrl());
        dto.setAddress(item.getAddress());
        if (item.getImageUrl() != null && !item.getImageUrl().isBlank()) {
            dto.setImages(List.of(item.getImageUrl()));
        }
        if (item.getResultDesc() != null && !item.getResultDesc().isBlank()) {
            dto.setResultDesc(item.getResultDesc());
        } else {
            dto.setResultDesc(buildFeedbackResultDesc(item.getStatus()));
        }
        return dto;
    }

    @Override
    public PublicScenarioDetailDto getScenarioDetail(Long scenarioId, Long userId) {
        PublishedScenarioRow published = publishMapper.selectPublishedByScenarioId(scenarioId);
        if (published == null) {
            throw new IllegalArgumentException("方案未发布或不存在");
        }

        PublicScenarioDetailDto dto = new PublicScenarioDetailDto();
        dto.setId(scenarioId);
        dto.setName(published.getName());
        dto.setDescription(published.getDescriptionForPublic());
        dto.setPublishedAt(published.getPublishedAt() != null ?
                published.getPublishedAt().toString() : "");

        int agreeCount = voteMapper.countAgreeByScenarioId(scenarioId);
        int disagreeCount = voteMapper.countDisagreeByScenarioId(scenarioId);
        dto.setAgreeCount(agreeCount);
        dto.setDisagreeCount(disagreeCount);
        dto.setTotalVoteCount(agreeCount + disagreeCount);
        dto.setHasVoted(userId != null && voteMapper.existsVoteByUserIdAndScenario(scenarioId, userId) > 0);
        dto.setBeforeText(buildBeforeCompareText());
        dto.setAfterText(buildGreenRatioCompareText(scenarioId, "改造后"));
        return dto;
    }

    @Override
    public UserStatsDto getUserStats(Long userId) {
        int voteCount = voteMapper.countByUserId(userId);
        int feedbackCount = feedbackMapper.countByUserId(userId);
        int points = (voteCount + feedbackCount) * 5 + 100; // 初始100分

        UserStatsDto dto = new UserStatsDto();
        dto.setPoints(points);
        dto.setVoteCount(voteCount);
        dto.setFeedbackCount(feedbackCount);
        dto.setRanking(calculateRanking(points));
        return dto;
    }

    private int calculateRanking(int points) {
        int activityScore = Math.max(0, points - 100) / 5;
        int rank = userMapper.countUsersWithHigherActivity(activityScore) + 1;
        return rank > 0 ? rank : 1;
    }

    @Override
    public List<PublicScenarioDto> getUpcomingScenarios() {
        List<SimulationScenario> scenarios = simulationScenarioMapper.selectUnpublishedScenarios();
        List<PublicScenarioDto> dtos = new ArrayList<>();
        for (SimulationScenario scenario : scenarios) {
            PublicScenarioDto dto = new PublicScenarioDto();
            dto.setId(scenario.getId());
            dto.setName(scenario.getName());
            dto.setDescription(scenario.getDescription());
            dto.setIsUpcoming(true);
            dto.setWaitDays(0);
            dtos.add(dto);
        }
        return dtos;
    }

    @Override
    public List<PublicScenarioDto> getHistoryVotes(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }
        List<UserScenarioVoteRow> rows = voteMapper.selectVoteHistoryByUserId(userId);
        if (rows.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> scenarioIds = rows.stream()
                .map(UserScenarioVoteRow::getScenarioId)
                .collect(Collectors.toList());
        Set<Long> publishedScenarioIds = new HashSet<>(publishMapper.selectPublishedScenarioIds(scenarioIds));

        List<PublicScenarioDto> dtos = new ArrayList<>();
        for (UserScenarioVoteRow row : rows) {
            PublicScenarioDto dto = new PublicScenarioDto();
            dto.setId(row.getScenarioId());
            dto.setName(row.getScenarioName());
            int agree = row.getAgreeCount() != null ? row.getAgreeCount() : 0;
            int disagree = row.getDisagreeCount() != null ? row.getDisagreeCount() : 0;
            dto.setAgreeCount(agree);
            dto.setDisagreeCount(disagree);
            dto.setTotalVoteCount(agree + disagree);
            boolean ongoing = publishedScenarioIds.contains(row.getScenarioId());
            dto.setOngoing(ongoing);
            dto.setIsHistory(!ongoing);
            if (row.getVotedAt() != null) {
                dto.setDate(row.getVotedAt().format(HISTORY_DATE_FMT));
            }
            dtos.add(dto);
        }
        return dtos;
    }

    private Long resolveBaselineScenarioId() {
        Long baselineId = simulationScenarioMapper.selectBaselineScenarioId();
        return baselineId != null ? baselineId : null;
    }

    private String buildBeforeCompareText() {
        String fromBaseline = buildGreenRatioCompareText(resolveBaselineScenarioId(), "改造前");
        if (fromBaseline != null) {
            return fromBaseline;
        }
        Float avg = streetViewPointMapper.avgGreenRatio();
        if (avg == null || avg <= 0) {
            return null;
        }
        int pct = Math.round(avg * 100);
        return "绿视率约 " + pct + "%（改造前）";
    }

    private String buildGreenRatioCompareText(Long scenarioId, String phaseLabel) {
        if (scenarioId == null) {
            return null;
        }
        Float avg = snapshotMapper.avgGreenRatioByScenarioId(scenarioId);
        if (avg == null || avg <= 0) {
            return null;
        }
        int pct = Math.round(avg * 100);
        return "绿视率约 " + pct + "%（" + phaseLabel + "）";
    }

    private String mapFacilityCategory(String category) {
        return FacilityTypeSupport.normalizeCategoryFilter(category);
    }

    private String mapFeedbackCategory(String category) {
        if (category == null) {
            return "建议";
        }
        return switch (category.toLowerCase()) {
            case "praise" -> "点赞";
            case "complaint" -> "投诉";
            default -> "建议";
        };
    }

    private String mapFeedbackStatus(String status) {
        if (status == null) {
            return "待处理";
        }
        return switch (status.toLowerCase()) {
            case "reviewed" -> "已处理";
            case "closed" -> "已关闭";
            default -> "待处理";
        };
    }

    private String buildFeedbackResultDesc(String status) {
        if (status == null) {
            return null;
        }
        return switch (status.toLowerCase()) {
            case "reviewed" -> "您的反馈已审阅，相关部门将跟进处理。";
            case "closed" -> "该反馈已结案，感谢您对城市建设的关注。";
            default -> null;
        };
    }

    private String normalizeVoteType(String voteType) {
        if (voteType == null) {
            throw new IllegalArgumentException("voteType 不能为空");
        }
        String normalized = voteType.trim().toLowerCase();
        if (!"agree".equals(normalized) && !"disagree".equals(normalized)) {
            throw new IllegalArgumentException("voteType 仅支持 agree 或 disagree");
        }
        return normalized;
    }

    private String getCategoryDescription(String category) {
        if (category == null) return "设施";
        switch (category.toLowerCase()) {
            case "hospital": return "医院";
            case "school": return "学校";
            case "park": return "公园";
            case "supermarket": return "超市";
            case "gym": return "健身房";
            case "restaurant": return "餐厅";
            case "bus_stop": return "公交站";
            case "metro": return "地铁站";
            case "fire_station": return "消防站";
            case "police": return "派出所";
            default: return category;
        }
    }
}
