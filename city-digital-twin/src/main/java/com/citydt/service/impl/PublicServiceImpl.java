package com.citydt.service.impl;

import com.citydt.mapper.PoiMapper;
import com.citydt.mapper.PublicFeedbackMapper;
import com.citydt.mapper.ScenarioPublishMapper;
import com.citydt.mapper.ScenarioVoteMapper;
import com.citydt.mapper.StreetViewPointMapper;
import com.citydt.model.dto.*;
import com.citydt.model.entity.PublicFeedback;
import com.citydt.model.entity.ScenarioPublish;
import com.citydt.model.entity.ScenarioVote;
import com.citydt.model.entity.StreetViewPoint;
import com.citydt.service.PublicService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class PublicServiceImpl implements PublicService {

    private static final double DEFAULT_RADIUS_METERS = 500.0;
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

    @Override
    @Transactional
    public FeedbackResultDto submitFeedback(PublicFeedbackDto dto, Long userId) {
        String userToken = userId != null ? String.valueOf(userId) : null;
        int result = feedbackMapper.insertFeedback(
                userId,
                userToken,
                "POINT(" + dto.getLng() + " " + dto.getLat() + ")",
                dto.getContent(),
                dto.getCategory(),
                dto.getAddress(),
                dto.getImageUrl(),
                "open");

        FeedbackResultDto resultDto = new FeedbackResultDto();
        if (result > 0) {
            resultDto.setSuccess(true);
            resultDto.setMessage("感谢您的反馈！");
            resultDto.setFeedbackId(null);
        } else {
            resultDto.setSuccess(false);
            resultDto.setMessage("提交失败，请重试");
        }
        return resultDto;
    }

    @Override
    public List<PublicScenarioDto> getPublishedScenarios() {
        List<ScenarioPublish> publishes = publishMapper.selectPublishedScenarios();
        List<PublicScenarioDto> dtos = new ArrayList<>();

        for (ScenarioPublish publish : publishes) {
            PublicScenarioDto scenarioDto = new PublicScenarioDto();
            scenarioDto.setId(publish.getScenarioId());
            String scenarioName = publishMapper.selectScenarioNameById(publish.getScenarioId());
            scenarioDto.setName(scenarioName);
            scenarioDto.setDescription(publish.getDescriptionForPublic());
            scenarioDto.setPublishedAt(publish.getPublishedAt() != null ?
                    publish.getPublishedAt().toString() : "");

            int agreeCount = voteMapper.countAgreeByScenarioId(publish.getScenarioId());
            int disagreeCount = voteMapper.countDisagreeByScenarioId(publish.getScenarioId());
            scenarioDto.setTotalVoteCount(agreeCount + disagreeCount);
            scenarioDto.setAgreeCount(agreeCount);
            scenarioDto.setDisagreeCount(disagreeCount);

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
        if (publishMapper.existsPublishedScenario(scenarioId) == 0) {
            throw new IllegalArgumentException("方案未发布或不存在");
        }
        PublicScenarioDetailDto dto = new PublicScenarioDetailDto();
        dto.setId(scenarioId);
        dto.setName(publishMapper.selectScenarioNameById(scenarioId));

        List<ScenarioPublish> publishes = publishMapper.selectPublishedScenarios();
        for (ScenarioPublish publish : publishes) {
            if (publish.getScenarioId().equals(scenarioId)) {
                dto.setDescription(publish.getDescriptionForPublic());
                dto.setPublishedAt(publish.getPublishedAt() != null ?
                        publish.getPublishedAt().toString() : "");
                break;
            }
        }

        int agreeCount = voteMapper.countAgreeByScenarioId(scenarioId);
        int disagreeCount = voteMapper.countDisagreeByScenarioId(scenarioId);
        dto.setAgreeCount(agreeCount);
        dto.setDisagreeCount(disagreeCount);
        dto.setTotalVoteCount(agreeCount + disagreeCount);
        dto.setHasVoted(voteMapper.existsVoteByUserIdAndScenario(scenarioId, userId) > 0);
        dto.setBeforeText("绿视率约 15%（改造前基准）");
        dto.setAfterText("绿视率预计提升至 28%（模拟改造后）");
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
        // 简单模拟排名逻辑
        if (points > 500) return 5;
        if (points > 300) return 12;
        if (points > 200) return 28;
        if (points > 150) return 42;
        return 99;
    }

    @Override
    public List<PublicScenarioDto> getUpcomingScenarios() {
        // 模拟即将开启的方案
        List<PublicScenarioDto> dtos = new ArrayList<>();
        
        PublicScenarioDto d1 = new PublicScenarioDto();
        d1.setId(201L);
        d1.setName("滨河公园景观提升改造");
        d1.setDescription("计划在滨河区域增设 2km 健身步道及 3 处亲水平台，打造市民休闲运动新地标。");
        d1.setIsUpcoming(true);
        d1.setWaitDays(5);
        dtos.add(d1);

        PublicScenarioDto d2 = new PublicScenarioDto();
        d2.setId(202L);
        d2.setName("城市数字大脑·交通优化工程");
        d2.setDescription("引入 AI 智能信号灯控制系统，优化中心城区 15 个主要路口的通行效率。");
        d2.setIsUpcoming(true);
        d2.setWaitDays(12);
        dtos.add(d2);

        return dtos;
    }

    @Override
    public List<PublicScenarioDto> getHistoryVotes() {
        // 模拟历史投票数据
        List<PublicScenarioDto> dtos = new ArrayList<>();

        PublicScenarioDto d1 = new PublicScenarioDto();
        d1.setId(101L);
        d1.setName("凌水路步行空间提升(一期)");
        d1.setAgreeCount(850);
        d1.setDisagreeCount(150);
        d1.setTotalVoteCount(1000);
        d1.setIsHistory(true);
        d1.setDate("2026-05-15");
        dtos.add(d1);

        PublicScenarioDto d2 = new PublicScenarioDto();
        d2.setId(102L);
        d2.setName("软件园夜间照明改造");
        d2.setAgreeCount(780);
        d2.setDisagreeCount(220);
        d2.setTotalVoteCount(1000);
        d2.setIsHistory(true);
        d2.setDate("2026-05-02");
        dtos.add(d2);

        PublicScenarioDto d3 = new PublicScenarioDto();
        d3.setId(103L);
        d3.setName("软件园北路路灯加装");
        d3.setAgreeCount(320);
        d3.setDisagreeCount(680);
        d3.setTotalVoteCount(1000);
        d3.setIsHistory(true);
        d3.setDate("2026-04-20");
        dtos.add(d3);

        return dtos;
    }

    private String mapFacilityCategory(String category) {
        if (category == null || category.isBlank() || "all".equalsIgnoreCase(category)) {
            return null;
        }
        if ("bus".equalsIgnoreCase(category)) {
            return "bus_stop";
        }
        return category.trim().toLowerCase();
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
