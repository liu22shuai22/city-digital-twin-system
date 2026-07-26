package com.citydt.controller;

import com.citydt.constant.AuthConstants;
import com.citydt.model.dto.*;
import jakarta.validation.Valid;
import com.citydt.service.AiChatService;
import com.citydt.service.AuthService;
import com.citydt.service.CitizenStreetPhotoService;
import com.citydt.service.FileStorageService;
import com.citydt.service.GeocodeService;
import com.citydt.service.ImageGenerationService;
import com.citydt.service.PublicService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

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
    private AuthService authService;

    @Autowired
    private CitizenStreetPhotoService citizenStreetPhotoService;

    @PostMapping("/ai/chat")
    public AiChatResponseDto aiChat(
            @Valid @RequestBody AiChatRequestDto dto,
            @RequestAttribute(value = AuthConstants.REQUEST_USER_ID, required = false) Long userId) {
        return aiChatService.chat(dto, userId);
    }

    @PostMapping(value = "/ai/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter aiChatStream(
            @Valid @RequestBody AiChatRequestDto dto,
            @RequestAttribute(value = AuthConstants.REQUEST_USER_ID, required = false) Long userId) {
        return aiChatService.streamChat(dto, userId);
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
    public List<com.citydt.model.entity.CitizenStreetPhoto> getStreetPhotosNearby(
            @RequestParam Double minLng,
            @RequestParam Double maxLng,
            @RequestParam Double minLat,
            @RequestParam Double maxLat) {
        return citizenStreetPhotoService.getPhotosByBounds(minLng, maxLng, minLat, maxLat);
    }

    @GetMapping("/photos/my")
    public List<com.citydt.model.entity.CitizenStreetPhoto> getMyPhotos(
            @RequestAttribute(AuthConstants.REQUEST_USER_ID) Long userId) {
        return citizenStreetPhotoService.getPhotosByUserId(userId);
    }

    @GetMapping("/photos/{id}")
    public com.citydt.model.entity.CitizenStreetPhoto getPhotoById(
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
    public List<PublicScenarioDto> getPublishedScenarios() {
        return publicService.getPublishedScenarios();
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

    @GetMapping("/scenarios/upcoming")
    public List<PublicScenarioDto> getUpcomingScenarios() {
        return publicService.getUpcomingScenarios();
    }

    @GetMapping("/scenarios/history")
    public List<PublicScenarioDto> getHistoryVotes() {
        return publicService.getHistoryVotes();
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
            @Valid @RequestBody ImageGenerationRequestDto dto) {
        return imageGenerationService.generateImage(
                dto.getPrompt(),
                dto.getNegativePrompt(),
                dto.getImageSize()
        );
    }
}
