package com.videostreaming.controller;

import com.videostreaming.dto.ApiResponse;
import com.videostreaming.dto.ReviewResponse;
import com.videostreaming.entity.*;
import com.videostreaming.service.ContentService;
import com.videostreaming.service.SubscriptionService;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/content")
public class ContentController {

    private final ContentService contentService;
    private final SubscriptionService subscriptionService;

    public ContentController(ContentService contentService, SubscriptionService subscriptionService) {
        this.contentService = contentService;
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/videos")
    public ApiResponse<List<Video>> videos(
            @RequestHeader(value = "X-Profile-Id", required = false) Integer profileId,
            Authentication authentication) {
        return ApiResponse.success("Published videos", contentService.publishedVideos(profileId, authentication));
    }

    @GetMapping("/videos/search")
    public ApiResponse<List<Video>> search(@RequestParam String query,
                                           @RequestHeader(value = "X-Profile-Id", required = false) Integer profileId,
                                           Authentication authentication) {
        return ApiResponse.success("Search results", contentService.searchVideos(query, profileId, authentication));
    }

    @GetMapping("/videos/type/{contentType}")
    public ApiResponse<List<Video>> videosByType(@PathVariable ContentType contentType,
                                                 @RequestHeader(value = "X-Profile-Id", required = false) Integer profileId,
                                                 Authentication authentication) {
        return ApiResponse.success("Content by type", contentService.videosByType(contentType, profileId, authentication));
    }

    @GetMapping("/categories/{categoryId}/videos")
    public ApiResponse<List<Video>> videosByCategory(@PathVariable Integer categoryId,
                                                     @RequestHeader(value = "X-Profile-Id", required = false) Integer profileId,
                                                     Authentication authentication) {
        return ApiResponse.success("Content by category", contentService.videosByCategory(categoryId, profileId, authentication));
    }

    @GetMapping("/videos/{videoId}")
    public ApiResponse<Video> video(@PathVariable Integer videoId,
                                    @RequestHeader(value = "X-Profile-Id", required = false) Integer profileId,
                                    Authentication authentication) {
        return ApiResponse.success("Video details", contentService.videoDetails(videoId, profileId, authentication));
    }

    @GetMapping("/videos/{videoId}/categories")
    public ApiResponse<List<VideoCategory>> videoCategories(@PathVariable Integer videoId,
                                                            @RequestHeader(value = "X-Profile-Id", required = false) Integer profileId,
                                                            Authentication authentication) {
        return ApiResponse.success("Video categories",
                contentService.videoCategories(videoId, profileId, authentication));
    }

    @GetMapping("/videos/{videoId}/seasons")
    public ApiResponse<List<Season>> seasons(@PathVariable Integer videoId,
                                             @RequestHeader(value = "X-Profile-Id", required = false) Integer profileId,
                                             Authentication authentication) {
        return ApiResponse.success("Series seasons", contentService.seasons(videoId, profileId, authentication));
    }

    @GetMapping("/seasons/{seasonId}/episodes")
    public ApiResponse<List<Episode>> episodes(@PathVariable Integer seasonId,
                                               @RequestHeader(value = "X-Profile-Id", required = false) Integer profileId,
                                               Authentication authentication) {
        return ApiResponse.success("Season episodes", contentService.episodes(seasonId, profileId, authentication));
    }

    @GetMapping("/videos/{videoId}/reviews")
    public ApiResponse<List<ReviewResponse>> reviews(
            @PathVariable Integer videoId,
            @RequestHeader(value = "X-Profile-Id", required = false) Integer profileId,
            Authentication authentication) {
        return ApiResponse.success("Video reviews", contentService.reviews(videoId, profileId, authentication));
    }

    @GetMapping("/categories")
    public ApiResponse<List<Category>> categories() {
        return ApiResponse.success("Categories", contentService.categories());
    }

    @GetMapping("/plans")
    public ApiResponse<List<SubscriptionPlan>> plans() {
        return ApiResponse.success("Active subscription plans", subscriptionService.activePlans());
    }
}
