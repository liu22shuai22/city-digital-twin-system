package com.citydt.controller;

import com.citydt.constant.AuthConstants;
import com.citydt.exception.UnauthorizedException;
import com.citydt.model.dto.*;
import jakarta.validation.Valid;
import com.citydt.service.AiChatService;
import com.citydt.service.AiRateLimiter;
import com.citydt.service.AuthService;
import com.citydt.service.CitizenStreetPhotoService;
import com.citydt.service.FileStorageService;
import com.citydt.service.GeocodeService;
import com.citydt.service.ImageGenerationService;
import com.citydt.service.PublicService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    @Autowired
    private PublicService publicService;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private GeocodeService geocodeService;

    @Autowired
    private AiChatService aiChatService;

    @Autowired
    private ImageGenerationService imageGenerationService;

    @Autowired
    private AiRateLimiter aiRateLimiter;

    @Autowired
    private AuthService authService;

    @Autowired
    private CitizenStreetPhotoService citizenStreetPhotoService;

    @PostMapping("/ai/chat")
    public AiChatResponseDto aiChat(
            @Valid @RequestBody AiChatRequestDto dto,
            @RequestAttribute(value = AuthConstants.REQUEST_USER_ID, required = false) Long userId,
            HttpServletRequest request) {
        // 公开接口忽略客户端传入的 systemPrompt，防止篡改助手人设
        dto.setSystemPrompt(null);
        return aiChatService.chat(dto, userId, extractClientIp(request), isAuthenticated());
    }

    @PostMapping(value = "/ai/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter aiChatStream(
            @Valid @RequestBody AiChatRequestDto dto,
            @RequestAttribute(value = AuthConstants.REQUEST_USER_ID, required = false) Long userId,
            HttpServletRequest request) {
        dto.setSystemPrompt(null);
        return aiChatService.streamChat(dto, userId, extractClientIp(request), isAuthenticated());
    }

    private static boolean isAuthenticated() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null
                && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken);
    }

    private static String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }

    @PostMapping(value = "/upload/feedback-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResultDto uploadFeedbackImage(@RequestParam("file") MultipartFile file) {
        return fileStorageService.storeFeedbackImage(file);
    }

    @PostMapping(value = "/photos/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StreetPhotoUploadResultDto uploadStreetPhoto(
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId,
            @RequestParam("lng") Double lng,
            @RequestParam("lat") Double lat,
            @RequestParam("image") MultipartFile image) {
        return citizenStreetPhotoService.uploadAndAnalyzePhoto(image, userId, lng, lat);
    }

    @GetMapping("/photos/nearby")
    public List<PublicStreetPhotoDto> getStreetPhotosNearby(
            @RequestParam Double minLng,
            @RequestParam Double maxLng,
            @RequestParam Double minLat,
            @RequestParam Double maxLat) {
        return citizenStreetPhotoService.getPhotosByBounds(minLng, maxLng, minLat, maxLat);
    }

    @GetMapping("/photos/my")
    public List<PublicStreetPhotoDto> getMyPhotos(
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return citizenStreetPhotoService.getPhotosByUserId(userId);
    }

    @GetMapping("/photos/{id}")
    public PublicStreetPhotoDto getPhotoById(
            @PathVariable Long id,
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return citizenStreetPhotoService.getPhotoById(id, userId);
    }

    @PostMapping(value = "/user/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserInfoDto uploadUserAvatar(
            @RequestParam("file") MultipartFile file,
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return authService.updateAvatar(userId, file);
    }

    @GetMapping("/geocode/reverse")
    public ReverseGeocodeDto reverseGeocode(
            @RequestParam Double lng,
            @RequestParam Double lat) {
        return geocodeService.reverseGeocode(lng, lat);
    }

    @PostMapping("/feedback")
    public FeedbackResultDto submitFeedback(
            @Valid @RequestBody PublicFeedbackDto dto,
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return publicService.submitFeedback(dto, userId);
    }

    @GetMapping("/scenarios")
    public List<PublicScenarioDto> getPublishedScenarios(
            @RequestAttribute(value = AuthConstants.REQUEST_USER_ID, required = false) Long userId) {
        return publicService.getPublishedScenarios(userId);
    }

    @PostMapping("/vote")
    public VoteResultDto submitVote(
            @Valid @RequestBody VoteDto dto,
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return publicService.submitVote(dto, userId);
    }

    @GetMapping("/facilities")
    public LifeCircleDto getLifeCircleAround(
            @RequestParam Double lng,
            @RequestParam Double lat,
            @RequestParam(required = false) String type) {
        return publicService.getLifeCircleAround(lng, lat, type);
    }

    @GetMapping("/my-feedbacks")
    public List<MyFeedbackItemDto> getMyFeedbacks(
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return publicService.getMyFeedbacks(userId);
    }

    @GetMapping("/feedbacks/{id}")
    public PublicFeedbackDetailDto getFeedbackDetail(
            @PathVariable Long id,
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return publicService.getFeedbackDetail(id, userId);
    }

    @GetMapping("/scenarios/{id}")
    public PublicScenarioDetailDto getScenarioDetail(
            @PathVariable Long id,
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return publicService.getScenarioDetail(id, userId);
    }

    @GetMapping("/user/stats")
    public UserStatsDto getUserStats(
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return publicService.getUserStats(userId);
    }

    @GetMapping("/user/profile")
    public UserProfileDto getUserProfile(
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return authService.getUserProfile(userId);
    }

    @GetMapping("/scenarios/upcoming")
    public List<PublicScenarioDto> getUpcomingScenarios() {
        return publicService.getUpcomingScenarios();
    }

    @GetMapping("/scenarios/history")
    public List<PublicScenarioDto> getHistoryVotes(
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return publicService.getHistoryVotes(userId);
    }

    @PutMapping("/user/profile")
    public UserInfoDto updateUserProfile(
            @Valid @RequestBody UpdateProfileRequestDto dto,
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return authService.updateProfile(userId, dto);
    }

    @PostMapping("/user/password")
    public void changeUserPassword(
            @Valid @RequestBody ChangePasswordRequestDto dto,
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        authService.changePassword(userId, dto);
    }

    @PostMapping("/ai/image/generate")
    public ImageGenerationResultDto generateImage(
            @Valid @RequestBody ImageGenerationRequestDto dto,
            @RequestAttribute(value = AuthConstants.REQUEST_USER_ID, required = false) Long userId) {
        if (userId == null) {
            throw new UnauthorizedException("请先登录后再使用 AI 生图");
        }
        aiRateLimiter.checkAndConsumeImage("user:" + userId);
        return imageGenerationService.generateImage(
                userId,
                dto.getPrompt(),
                dto.getNegativePrompt(),
                dto.getImageSize(),
                dto.getPhotoId());
    }

    @GetMapping("/ai/images/my")
    public List<ImageGenerationResultDto> listMyAiImages(
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId,
            @RequestParam(value = "limit", required = false, defaultValue = "20") Integer limit) {
        return imageGenerationService.listMyImages(userId, limit == null ? 20 : limit);
    }
}
