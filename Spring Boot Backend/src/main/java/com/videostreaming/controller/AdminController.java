package com.videostreaming.controller;

import com.videostreaming.dto.*;
import com.videostreaming.entity.*;
import com.videostreaming.repository.PaymentRepository;
import com.videostreaming.repository.StreamingSessionRepository;
import com.videostreaming.repository.SubscriptionRepository;
import com.videostreaming.repository.UserRepository;
import com.videostreaming.repository.VideoRepository;
import com.videostreaming.service.AdminService;
import com.videostreaming.service.ContentService;
import com.videostreaming.service.FileStorageService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final ContentService contentService;
    private final FileStorageService fileStorageService;
    private final UserRepository userRepository;
    private final VideoRepository videoRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRepository paymentRepository;
    private final StreamingSessionRepository streamingSessionRepository;

    public AdminController(AdminService adminService, ContentService contentService,
                           FileStorageService fileStorageService, UserRepository userRepository,
                           VideoRepository videoRepository, SubscriptionRepository subscriptionRepository,
                           PaymentRepository paymentRepository, StreamingSessionRepository streamingSessionRepository) {
        this.adminService = adminService;
        this.contentService = contentService;
        this.fileStorageService = fileStorageService;
        this.userRepository = userRepository;
        this.videoRepository = videoRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentRepository = paymentRepository;
        this.streamingSessionRepository = streamingSessionRepository;
    }

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<Category>> addCategory(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Category created", adminService.addCategory(request)));
    }

    @GetMapping("/categories")
    public ApiResponse<List<Category>> categories() {
        return ApiResponse.success("All categories", contentService.categories());
    }

    @PutMapping("/categories/{categoryId}/status")
    public ApiResponse<Category> updateCategoryStatus(@PathVariable Integer categoryId,
                                                      @RequestParam CommonStatus status) {
        return ApiResponse.success("Category status updated",
                adminService.updateCategoryStatus(categoryId, status));
    }

    @PostMapping("/uploads")
    public ResponseEntity<ApiResponse<Map<String, String>>> upload(@RequestParam("file") MultipartFile file) {
        String url = fileStorageService.store(file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("File uploaded", Map.of("url", url)));
    }

    @PostMapping("/uploads/images/{kind}")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadImage(
            @PathVariable String kind, @RequestParam("file") MultipartFile file) {
        String url = fileStorageService.storeImage(kind, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Image uploaded", Map.of("url", url)));
    }

    @PostMapping("/videos")
    public ResponseEntity<ApiResponse<Video>> addVideo(@Valid @RequestBody VideoRequest request,
                                                       Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Video created", adminService.addVideo(request, authentication)));
    }

    @PutMapping("/videos/{videoId}")
    public ApiResponse<Video> updateVideo(@PathVariable Integer videoId,
                                          @Valid @RequestBody VideoRequest request) {
        return ApiResponse.success("Video updated", adminService.updateVideo(videoId, request));
    }

    @DeleteMapping("/videos/{videoId}")
    public ApiResponse<Video> removeVideo(@PathVariable Integer videoId) {
        return ApiResponse.success("Video removed", adminService.removeVideo(videoId));
    }

    @GetMapping("/videos")
    public ApiResponse<List<Video>> videos() {
        return ApiResponse.success("All videos", videoRepository.findAll());
    }

    @GetMapping("/videos/{videoId}")
    public ApiResponse<Video> video(@PathVariable Integer videoId) {
        return ApiResponse.success("Video details", adminService.video(videoId));
    }

    @GetMapping("/videos/{videoId}/categories")
    public ApiResponse<List<VideoCategory>> videoCategories(@PathVariable Integer videoId) {
        return ApiResponse.success("Video categories", adminService.videoCategories(videoId));
    }

    @GetMapping("/videos/{videoId}/seasons")
    public ApiResponse<List<Season>> videoSeasons(@PathVariable Integer videoId) {
        return ApiResponse.success("All video seasons", adminService.videoSeasons(videoId));
    }

    @GetMapping("/seasons/{seasonId}/episodes")
    public ApiResponse<List<Episode>> seasonEpisodes(@PathVariable Integer seasonId) {
        return ApiResponse.success("All season episodes", adminService.seasonEpisodes(seasonId));
    }

    @GetMapping("/videos/{videoId}/preview-media")
    public ResponseEntity<Resource> previewMedia(
            @PathVariable Integer videoId,
            @RequestParam(required = false) Integer episodeId) throws IOException {
        String mediaUrl = adminService.previewMediaUrl(videoId, episodeId);
        String prefix = "/api/user/media/";
        if (!mediaUrl.startsWith(prefix) || mediaUrl.substring(prefix.length()).contains("/")) {
            throw new com.videostreaming.exception.ApiException(
                    "Admin preview proxy supports uploaded video files only");
        }
        Path file = fileStorageService.resolve(mediaUrl.substring(prefix.length()));
        String contentType = Files.probeContentType(file);
        return ResponseEntity.ok()
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .contentType(contentType == null
                        ? MediaType.APPLICATION_OCTET_STREAM
                        : MediaType.parseMediaType(contentType))
                .contentLength(Files.size(file))
                .body(new FileSystemResource(file));
    }

    @PostMapping("/seasons")
    public ResponseEntity<ApiResponse<Season>> addSeason(@Valid @RequestBody SeasonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Season created", adminService.addSeason(request)));
    }

    @PostMapping("/episodes")
    public ResponseEntity<ApiResponse<Episode>> addEpisode(@Valid @RequestBody EpisodeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Episode created", adminService.addEpisode(request)));
    }

    @PostMapping("/plans")
    public ResponseEntity<ApiResponse<SubscriptionPlan>> addPlan(
            @Valid @RequestBody SubscriptionPlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Subscription plan created", adminService.addPlan(request)));
    }

    @GetMapping("/plans")
    public ApiResponse<List<SubscriptionPlan>> plans() {
        return ApiResponse.success("All subscription plans", adminService.plans());
    }

    @PutMapping("/plans/{planId}/status")
    public ApiResponse<SubscriptionPlan> updatePlanStatus(@PathVariable Integer planId,
                                                          @RequestParam CommonStatus status) {
        return ApiResponse.success("Subscription plan status updated",
                adminService.updatePlanStatus(planId, status));
    }

    @PutMapping("/plans/{planId}")
    public ApiResponse<SubscriptionPlan> updatePlan(@PathVariable Integer planId,
                                                     @Valid @RequestBody SubscriptionPlanRequest request) {
        return ApiResponse.success("Subscription plan updated", adminService.updatePlan(planId, request));
    }

    @PutMapping("/reviews/{reviewId}/status")
    public ApiResponse<Review> updateReviewStatus(@PathVariable Integer reviewId,
                                                  @RequestParam ReviewStatus status) {
        return ApiResponse.success("Review status updated",
                adminService.updateReviewStatus(reviewId, status));
    }

    @GetMapping("/users")
    public ApiResponse<List<User>> users() {
        return ApiResponse.success("All users", userRepository.findAll());
    }

    @PutMapping("/users/{userId}/status")
    public ApiResponse<User> updateUserStatus(@PathVariable Integer userId, @RequestParam UserStatus status) {
        return ApiResponse.success("User status updated", adminService.updateUserStatus(userId, status));
    }

    @GetMapping("/subscriptions")
    public ApiResponse<List<Subscription>> subscriptions() {
        return ApiResponse.success("All subscriptions", subscriptionRepository.findAll());
    }

    @GetMapping("/payments")
    public ApiResponse<List<Payment>> payments() {
        return ApiResponse.success("All payments", paymentRepository.findAll());
    }

    @GetMapping("/streaming-sessions")
    public ApiResponse<List<StreamingSession>> streamingSessions() {
        return ApiResponse.success("All streaming sessions", streamingSessionRepository.findAll());
    }
}
