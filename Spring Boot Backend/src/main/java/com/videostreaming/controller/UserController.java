package com.videostreaming.controller;

import com.videostreaming.dto.*;
import com.videostreaming.entity.*;
import com.videostreaming.service.RazorpayPaymentService;
import com.videostreaming.service.RecommendationService;
import com.videostreaming.service.SubscriptionService;
import com.videostreaming.service.UserActivityService;
import com.videostreaming.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;
    private final SubscriptionService subscriptionService;
    private final RazorpayPaymentService razorpayPaymentService;
    private final RecommendationService recommendationService;
    private final UserActivityService activityService;

    public UserController(UserService userService, SubscriptionService subscriptionService,
                          RazorpayPaymentService razorpayPaymentService,
                          RecommendationService recommendationService,
                          UserActivityService activityService) {
        this.userService = userService;
        this.subscriptionService = subscriptionService;
        this.razorpayPaymentService = razorpayPaymentService;
        this.recommendationService = recommendationService;
        this.activityService = activityService;
    }

    @GetMapping("/me")
    public ApiResponse<User> me(Authentication authentication) {
        return ApiResponse.success("Logged in user", userService.currentUser(authentication));
    }

    @PostMapping("/profiles")
    public ResponseEntity<ApiResponse<UserProfile>> createProfile(Authentication authentication,
                                                                  @Valid @RequestBody ProfileRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Profile created", userService.createProfile(authentication, request)));
    }

    @GetMapping("/profiles")
    public ApiResponse<List<UserProfile>> profiles(Authentication authentication) {
        return ApiResponse.success("My profiles", userService.myProfiles(authentication));
    }

    @PutMapping("/profiles/{profileId}")
    public ApiResponse<UserProfile> updateProfile(@PathVariable Integer profileId, Authentication authentication,
                                                  @Valid @RequestBody ProfileRequest request) {
        return ApiResponse.success("Profile updated",
                userService.updateProfile(profileId, authentication, request));
    }

    @PostMapping(value = "/profiles/{profileId}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserProfile>> uploadProfilePhoto(
            @PathVariable Integer profileId, @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Profile photo uploaded",
                        userService.uploadProfilePhoto(profileId, authentication, file)));
    }

    @GetMapping("/profiles/{profileId}/photo")
    public ResponseEntity<Resource> profilePhoto(@PathVariable Integer profileId,
                                                  Authentication authentication) throws IOException {
        Path file = userService.profilePhoto(profileId, authentication);
        String contentType = Files.probeContentType(file);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache().cachePrivate())
                .contentType(contentType == null
                        ? MediaType.APPLICATION_OCTET_STREAM
                        : MediaType.parseMediaType(contentType))
                .contentLength(Files.size(file))
                .body(new FileSystemResource(file));
    }

    @DeleteMapping("/profiles/{profileId}")
    public ApiResponse<Void> deleteProfile(@PathVariable Integer profileId, Authentication authentication) {
        userService.deleteProfile(profileId, authentication);
        return ApiResponse.success("Profile deleted", null);
    }

    @PostMapping("/subscriptions")
    public ResponseEntity<ApiResponse<RazorpayOrderResponse>> subscribe(Authentication authentication,
                                                                        @Valid @RequestBody SubscribeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Payment order created",
                        razorpayPaymentService.createOrder(authentication, request)));
    }

    @PostMapping("/payments/razorpay/order")
    public ResponseEntity<ApiResponse<RazorpayOrderResponse>> createRazorpayOrder(
            Authentication authentication, @Valid @RequestBody CreateRazorpayOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Payment order created",
                        razorpayPaymentService.createOrder(authentication, request)));
    }

    @PostMapping("/payments/razorpay/verify")
    public ApiResponse<PaymentVerificationResponse> verifyRazorpayPayment(
            Authentication authentication, @Valid @RequestBody VerifyRazorpayPaymentRequest request) {
        return ApiResponse.success("Payment verified and subscription activated",
                razorpayPaymentService.verify(authentication, request));
    }

    @GetMapping("/subscriptions")
    public ApiResponse<List<Subscription>> subscriptions(Authentication authentication) {
        return ApiResponse.success("My subscriptions", subscriptionService.mySubscriptions(authentication));
    }

    @PutMapping("/subscriptions/{subscriptionId}/cancel")
    public ApiResponse<Subscription> cancelSubscription(@PathVariable Integer subscriptionId,
                                                        Authentication authentication) {
        return ApiResponse.success("Subscription cancelled",
                subscriptionService.cancel(authentication, subscriptionId));
    }

    @GetMapping("/payments")
    public ApiResponse<List<Payment>> payments(Authentication authentication) {
        return ApiResponse.success("My payments", subscriptionService.myPayments(authentication));
    }

    @PostMapping("/profiles/{profileId}/watchlist/{videoId}")
    public ResponseEntity<ApiResponse<Watchlist>> addToWatchlist(@PathVariable Integer profileId,
                                                                 @PathVariable Integer videoId,
                                                                 Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Added to watchlist",
                        activityService.addToWatchlist(profileId, videoId, authentication)));
    }

    @GetMapping("/profiles/{profileId}/watchlist")
    public ApiResponse<List<Watchlist>> watchlist(@PathVariable Integer profileId,
                                                  Authentication authentication) {
        return ApiResponse.success("My watchlist", activityService.watchlist(profileId, authentication));
    }

    @DeleteMapping("/profiles/{profileId}/watchlist/{videoId}")
    public ApiResponse<Void> removeFromWatchlist(@PathVariable Integer profileId, @PathVariable Integer videoId,
                                                 Authentication authentication) {
        activityService.removeFromWatchlist(profileId, videoId, authentication);
        return ApiResponse.success("Removed from watchlist", null);
    }

    @PostMapping("/profiles/{profileId}/history")
    public ApiResponse<WatchHistory> saveProgress(@PathVariable Integer profileId,
                                                  @Valid @RequestBody WatchProgressRequest request,
                                                  Authentication authentication) {
        return ApiResponse.success("Watch progress saved",
                activityService.saveProgress(profileId, request, authentication));
    }

    @GetMapping("/profiles/{profileId}/continue-watching")
    public ApiResponse<List<WatchHistory>> continueWatching(@PathVariable Integer profileId,
                                                            Authentication authentication) {
        return ApiResponse.success("Continue watching", activityService.continueWatching(profileId, authentication));
    }

    @GetMapping("/profiles/{profileId}/recommendations")
    public ApiResponse<List<RecommendationDto>> recommendations(
            @PathVariable Integer profileId,
            @RequestParam(defaultValue = "20") Integer limit,
            Authentication authentication) {
        return ApiResponse.success("Personalized recommendations",
                recommendationService.getRecommendations(profileId, authentication, limit));
    }

    @PostMapping("/profiles/{profileId}/likes/{videoId}")
    public ApiResponse<VideoLike> like(@PathVariable Integer profileId, @PathVariable Integer videoId,
                                       Authentication authentication) {
        return ApiResponse.success("Video liked", activityService.like(profileId, videoId, authentication));
    }

    @PutMapping("/profiles/{profileId}/likes/{videoId}/unlike")
    public ApiResponse<VideoLike> unlike(@PathVariable Integer profileId, @PathVariable Integer videoId,
                                         Authentication authentication) {
        return ApiResponse.success("Video unliked", activityService.unlike(profileId, videoId, authentication));
    }

    @GetMapping("/profiles/{profileId}/likes/{videoId}")
    public ApiResponse<Boolean> likeState(@PathVariable Integer profileId, @PathVariable Integer videoId,
                                          Authentication authentication) {
        return ApiResponse.success("Video like state",
                activityService.isLiked(profileId, videoId, authentication));
    }

    @GetMapping("/videos/{videoId}/likes/count")
    public ApiResponse<Long> likeCount(@PathVariable Integer videoId) {
        return ApiResponse.success("Video like count", activityService.likeCount(videoId));
    }

    @PostMapping("/profiles/{profileId}/reviews")
    public ApiResponse<Review> review(@PathVariable Integer profileId, @Valid @RequestBody ReviewRequest request,
                                      Authentication authentication) {
        return ApiResponse.success("Review saved", activityService.review(profileId, request, authentication));
    }

    @PostMapping("/profiles/{profileId}/search-history")
    public ApiResponse<SearchHistory> saveSearch(@PathVariable Integer profileId, @RequestParam String query,
                                                 Authentication authentication) {
        return ApiResponse.success("Search saved", activityService.saveSearch(profileId, query, authentication));
    }

    @GetMapping("/profiles/{profileId}/search-history")
    public ApiResponse<List<SearchHistory>> searchHistory(@PathVariable Integer profileId,
                                                          Authentication authentication) {
        return ApiResponse.success("Search history", activityService.searchHistory(profileId, authentication));
    }

    @PostMapping("/profiles/{profileId}/streaming-sessions")
    public ResponseEntity<ApiResponse<StreamingSession>> startStreaming(
            @PathVariable Integer profileId, @Valid @RequestBody StreamingSessionRequest request,
            Authentication authentication, HttpServletRequest httpRequest) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Streaming session started",
                        activityService.startStreaming(profileId, request, authentication, httpRequest)));
    }

    @PutMapping("/streaming-sessions/{sessionId}/end")
    public ApiResponse<StreamingSession> endStreaming(@PathVariable Integer sessionId,
                                                      Authentication authentication) {
        return ApiResponse.success("Streaming session ended",
                activityService.endStreaming(sessionId, authentication));
    }

    @PutMapping("/streaming-sessions/{sessionId}/heartbeat")
    public ApiResponse<StreamingSession> heartbeat(@PathVariable Integer sessionId,
                                                    Authentication authentication) {
        return ApiResponse.success("Streaming session heartbeat recorded",
                activityService.heartbeat(sessionId, authentication));
    }

    @GetMapping("/profiles/{profileId}/streaming-sessions")
    public ApiResponse<List<StreamingSession>> streamingSessions(@PathVariable Integer profileId,
                                                                  Authentication authentication) {
        return ApiResponse.success("Profile streaming sessions",
                activityService.streamingSessions(profileId, authentication));
    }

    @PostMapping("/profiles/{profileId}/shares")
    public ResponseEntity<ApiResponse<VideoShare>> share(@PathVariable Integer profileId,
                                                         @Valid @RequestBody ShareRequest request,
                                                         Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Share link created",
                        activityService.share(profileId, request, authentication)));
    }

    @GetMapping("/profiles/{profileId}/shares")
    public ApiResponse<List<VideoShare>> shares(@PathVariable Integer profileId,
                                                Authentication authentication) {
        return ApiResponse.success("Share history", activityService.shares(profileId, authentication));
    }

    @GetMapping("/notifications")
    public ApiResponse<List<Notification>> notifications(Authentication authentication) {
        return ApiResponse.success("My notifications", activityService.notifications(authentication));
    }

    @PutMapping("/notifications/{notificationId}/read")
    public ApiResponse<Notification> readNotification(@PathVariable Integer notificationId,
                                                      Authentication authentication) {
        return ApiResponse.success("Notification marked as read",
                activityService.readNotification(notificationId, authentication));
    }
}
