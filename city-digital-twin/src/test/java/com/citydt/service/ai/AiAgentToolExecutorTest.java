package com.citydt.service.ai;

import com.citydt.model.dto.AiChatRequestDto;
import com.citydt.model.dto.LifeCircleDto;
import com.citydt.model.dto.NearbyFacilityDto;
import com.citydt.model.dto.PublicScenarioDto;
import com.citydt.model.dto.VitalityAroundDto;
import com.citydt.service.PublicService;
import com.citydt.service.RoadVitalityService;
import com.citydt.service.VitalityService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.agent.tool.ToolSpecifications;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

/**
 * Agent 工具链冒烟：确认卡 / 导航 JSON 契约 + LC4j 工具注册完整性。
 */
@ExtendWith(MockitoExtension.class)
class AiAgentToolExecutorTest {

    @Mock
    private VitalityService vitalityService;
    @Mock
    private RoadVitalityService roadVitalityService;
    @Mock
    private PublicService publicService;
    @Mock
    private SystemKnowledgeService systemKnowledgeService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private AgentSessionStore sessionStore;
    private AiAgentToolExecutor tools;

    @BeforeEach
    void setUp() {
        sessionStore = new AgentSessionStore();
        tools = new AiAgentToolExecutor(
                vitalityService,
                roadVitalityService,
                publicService,
                sessionStore,
                objectMapper,
                systemKnowledgeService);
    }

    @Test
    void langchain4jRegistersExpectedCitizenTools() {
        List<ToolSpecification> specs = ToolSpecifications.toolSpecificationsFrom(tools);
        Set<String> names = specs.stream().map(ToolSpecification::name).collect(Collectors.toSet());

        assertTrue(names.containsAll(Set.of(
                "get_current_vitality",
                "get_nearby_facilities",
                "get_city_vitality",
                "navigate_app",
                "open_feedback",
                "open_life_circle",
                "set_map_location",
                "list_scenarios",
                "propose_feedback",
                "propose_vote",
                "propose_street_photo",
                "search_system_knowledge"
        )));
        assertEquals(12, names.size());
    }

    @Test
    void searchSystemKnowledgeDelegatesToService() {
        when(systemKnowledgeService.search("怎么提建议")).thenReturn("【系统知识检索结果】提建议步骤…");
        String text = tools.searchSystemKnowledge("怎么提建议");
        assertTrue(text.contains("提建议"));
    }

    @Test
    void openLifeCircleEmitsNavigateAction() throws Exception {
        String json = tools.openLifeCircle("医院", 116.4, 39.9, "mem-1");
        JsonNode action = objectMapper.readTree(json).path("client_action");

        assertEquals("navigate", action.path("name").asText());
        assertEquals("/life-circle", action.path("path").asText());
        assertEquals("hospital", action.path("query").path("category").asText());
        assertEquals("116.4", action.path("query").path("lng").asText());
    }

    @Test
    void proposeFeedbackUsesSessionLocationAndConfirmCard() throws Exception {
        AiChatRequestDto.LocationDto loc = new AiChatRequestDto.LocationDto();
        loc.setLng(116.3);
        loc.setLat(39.8);
        loc.setAddress("测试路 1 号");
        sessionStore.begin("m1", loc);

        String json = tools.proposeFeedback("投诉", "路边坑洼积水", "m1");
        JsonNode action = objectMapper.readTree(json).path("client_action");

        assertEquals("confirm", action.path("name").asText());
        assertEquals("submit_feedback", action.path("confirmType").asText());
        assertEquals("投诉", action.path("payload").path("category").asText());
        assertEquals("路边坑洼积水", action.path("payload").path("content").asText());
        assertEquals(116.3, action.path("payload").path("lng").asDouble(), 1e-6);
        assertEquals("测试路 1 号", action.path("payload").path("address").asText());
    }

    @Test
    void navigateAppMapsPhotoHistory() throws Exception {
        String json = tools.navigateApp("photo-history");
        JsonNode action = objectMapper.readTree(json).path("client_action");
        assertEquals("/photo-history", action.path("path").asText());
    }

    @Test
    void getCurrentVitalityReadsLocationFromSession() {
        AiChatRequestDto.LocationDto loc = new AiChatRequestDto.LocationDto();
        loc.setLng(116.1);
        loc.setLat(39.1);
        sessionStore.begin("v1", loc);

        VitalityAroundDto data = new VitalityAroundDto();
        data.setHasVitalityData(true);
        data.setVitalityScore(78.0);
        data.setGreenViewLabel("较好");
        when(roadVitalityService.getRoadVitalityAround(116.1, 39.1, 500.0)).thenReturn(data);

        String text = tools.getCurrentVitality(null, null, "v1");
        assertTrue(text.contains("78"));
        assertTrue(text.contains("较好"));
    }

    @Test
    void listScenariosIncludesIdsForVoting() {
        PublicScenarioDto s = new PublicScenarioDto();
        s.setId(42L);
        s.setName("样板街改造");
        s.setAgreeCount(3);
        s.setDisagreeCount(1);
        when(publicService.getPublishedScenarios(isNull())).thenReturn(List.of(s));

        String text = tools.listScenarios("mem-list");
        assertTrue(text.contains("id=42"));
        assertTrue(text.contains("样板街改造"));
        assertTrue(text.contains("propose_vote"));
    }

    @Test
    void listScenariosPassesSessionUserId() {
        PublicScenarioDto s = new PublicScenarioDto();
        s.setId(7L);
        s.setName("已投方案");
        s.setHasVoted(true);
        sessionStore.begin("mem-u", null, 99L);
        when(publicService.getPublishedScenarios(99L)).thenReturn(List.of(s));

        String text = tools.listScenarios("mem-u");
        assertTrue(text.contains("id=7"));
        assertTrue(text.contains("你已投过"));
    }

    @Test
    void getNearbyFacilitiesFallsBackWhenTypeEmpty() {
        AiChatRequestDto.LocationDto loc = new AiChatRequestDto.LocationDto();
        loc.setLng(116.0);
        loc.setLat(39.0);
        sessionStore.begin("f1", loc);

        LifeCircleDto emptyTyped = new LifeCircleDto();
        emptyTyped.setFacilities(List.of());
        NearbyFacilityDto park = new NearbyFacilityDto();
        park.setName("市民公园");
        park.setCategoryLabel("公园");
        park.setDistance(120.0);
        LifeCircleDto all = new LifeCircleDto();
        all.setFacilities(List.of(park));

        when(publicService.getLifeCircleAround(anyDouble(), anyDouble(), any()))
                .thenAnswer(inv -> {
                    Object type = inv.getArgument(2);
                    if (type != null && !String.valueOf(type).isBlank()) {
                        return emptyTyped;
                    }
                    return all;
                });

        String text = tools.getNearbyFacilities(null, null, "医院", 5, "f1");
        assertTrue(text.contains("市民公园"));
        assertTrue(text.contains("医院"));
    }
}
