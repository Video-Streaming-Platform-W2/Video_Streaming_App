package com.videostreaming.service;

import com.videostreaming.dto.*;
import com.videostreaming.entity.*;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.*;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final CategoryRepository categoryRepository;
    private final VideoRepository videoRepository;
    private final VideoCategoryRepository videoCategoryRepository;
    private final SeasonRepository seasonRepository;
    private final EpisodeRepository episodeRepository;
    private final SubscriptionPlanRepository planRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final UserService userService;

    public AdminService(CategoryRepository categoryRepository, VideoRepository videoRepository,
                        VideoCategoryRepository videoCategoryRepository, SeasonRepository seasonRepository,
                        EpisodeRepository episodeRepository, SubscriptionPlanRepository planRepository,
                        UserRepository userRepository, ReviewRepository reviewRepository, UserService userService) {
        this.categoryRepository = categoryRepository;
        this.videoRepository = videoRepository;
        this.videoCategoryRepository = videoCategoryRepository;
        this.seasonRepository = seasonRepository;
        this.episodeRepository = episodeRepository;
        this.planRepository = planRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.userService = userService;
    }

    public Category addCategory(CategoryRequest request) {
        if (categoryRepository.findByCategoryName(request.getCategoryName()).isPresent()) {
            throw new ApiException("Category already exists");
        }
        Category category = new Category();
        category.setCategoryName(request.getCategoryName());
        category.setDescription(request.getDescription());
        return categoryRepository.save(category);
    }

    @Transactional
    public Video addVideo(VideoRequest request, Authentication authentication) {
        Video video = mapVideo(new Video(), request);
        video.setUploadedBy(userService.currentUser(authentication).getUserId());
        Video saved = videoRepository.save(video);
        saveVideoCategories(saved.getVideoId(), request.getCategoryIds());
        return saved;
    }

    @Transactional
    public Video updateVideo(Integer videoId, VideoRequest request) {
        Video video = videoRepository.findById(videoId).orElseThrow(() -> new ApiException("Video not found"));
        Video saved = videoRepository.save(mapVideo(video, request));
        videoCategoryRepository.deleteByVideoId(videoId);
        saveVideoCategories(videoId, request.getCategoryIds());
        return saved;
    }

    public Video removeVideo(Integer videoId) {
        Video video = videoRepository.findById(videoId).orElseThrow(() -> new ApiException("Video not found"));
        video.setStatus(ContentStatus.REMOVED);
        return videoRepository.save(video);
    }

    public Video video(Integer videoId) {
        return videoRepository.findById(videoId).orElseThrow(() -> new ApiException("Video not found"));
    }

    public List<VideoCategory> videoCategories(Integer videoId) {
        if (!videoRepository.existsById(videoId)) throw new ApiException("Video not found");
        return videoCategoryRepository.findByVideoId(videoId);
    }

    public List<Season> videoSeasons(Integer videoId) {
        video(videoId);
        return seasonRepository.findByVideoId(videoId);
    }

    public List<Episode> seasonEpisodes(Integer seasonId) {
        if (!seasonRepository.existsById(seasonId)) throw new ApiException("Season not found");
        return episodeRepository.findBySeasonId(seasonId);
    }

    public String previewMediaUrl(Integer videoId, Integer episodeId) {
        Video video = video(videoId);
        if (episodeId == null) {
            return requireMediaUrl(video.getVideoUrl());
        }
        Episode episode = episodeRepository.findById(episodeId)
                .orElseThrow(() -> new ApiException("Episode not found"));
        Season season = seasonRepository.findById(episode.getSeasonId())
                .orElseThrow(() -> new ApiException("Season not found"));
        if (!videoId.equals(season.getVideoId())) {
            throw new ApiException("Episode does not belong to this video");
        }
        return requireMediaUrl(episode.getVideoUrl());
    }

    public Season addSeason(SeasonRequest request) {
        Season season = new Season();
        season.setVideoId(request.getVideoId());
        season.setSeasonNumber(request.getSeasonNumber());
        season.setTitle(request.getTitle());
        season.setDescription(request.getDescription());
        season.setReleaseYear(request.getReleaseYear());
        return seasonRepository.save(season);
    }

    public Episode addEpisode(EpisodeRequest request) {
        Episode episode = new Episode();
        episode.setSeasonId(request.getSeasonId());
        episode.setEpisodeNumber(request.getEpisodeNumber());
        episode.setTitle(request.getTitle());
        episode.setDescription(request.getDescription());
        episode.setDurationMinutes(request.getDurationMinutes());
        episode.setThumbnailName(request.getThumbnailName());
        episode.setVideoUrl(request.getVideoUrl());
        episode.setReleaseDate(request.getReleaseDate());
        episode.setStatus(ContentStatus.PUBLISHED);
        return episodeRepository.save(episode);
    }

    public SubscriptionPlan addPlan(SubscriptionPlanRequest request) {
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setPlanName(request.getPlanName());
        plan.setDescription(request.getDescription());
        plan.setPrice(request.getPrice());
        plan.setDurationDays(request.getDurationDays());
        plan.setMaxScreens(request.getMaxScreens() == null ? 1 : request.getMaxScreens());
        plan.setVideoQuality(request.getVideoQuality() == null ? VideoQuality.HD : request.getVideoQuality());
        plan.setAllowedVideoLevels(request.getAllowedVideoLevels());
        return planRepository.save(plan);
    }

    public List<SubscriptionPlan> plans() {
        return planRepository.findAll();
    }

    public SubscriptionPlan updatePlan(Integer planId, SubscriptionPlanRequest request) {
        SubscriptionPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ApiException("Subscription plan not found"));
        plan.setPlanName(request.getPlanName());
        plan.setDescription(request.getDescription());
        plan.setPrice(request.getPrice());
        plan.setDurationDays(request.getDurationDays());
        plan.setMaxScreens(request.getMaxScreens() == null ? 1 : request.getMaxScreens());
        plan.setVideoQuality(request.getVideoQuality() == null ? VideoQuality.HD : request.getVideoQuality());
        plan.setAllowedVideoLevels(request.getAllowedVideoLevels());
        return planRepository.save(plan);
    }

    public User updateUserStatus(Integer userId, UserStatus status) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ApiException("User not found"));
        if (user.getRole() == Role.ADMIN) {
            throw new ApiException("Admin account status cannot be changed here");
        }
        user.setStatus(status);
        return userRepository.save(user);
    }

    public Category updateCategoryStatus(Integer categoryId, CommonStatus status) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ApiException("Category not found"));
        category.setStatus(status);
        return categoryRepository.save(category);
    }

    public SubscriptionPlan updatePlanStatus(Integer planId, CommonStatus status) {
        SubscriptionPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ApiException("Subscription plan not found"));
        plan.setStatus(status);
        return planRepository.save(plan);
    }

    public Review updateReviewStatus(Integer reviewId, ReviewStatus status) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ApiException("Review not found"));
        review.setStatus(status);
        return reviewRepository.save(review);
    }

    private Video mapVideo(Video video, VideoRequest request) {
        video.setTitle(request.getTitle());
        video.setDescription(request.getDescription());
        video.setContentType(request.getContentType());
        video.setReleaseYear(request.getReleaseYear());
        video.setDurationMinutes(request.getDurationMinutes());
        video.setLanguage(request.getLanguage());
        video.setAgeRating(request.getAgeRating() == null ? AgeRating.ALL : request.getAgeRating());
        video.setAccessLevel(request.getAccessLevel() == null ? VideoAccessLevel.FREE : request.getAccessLevel());
        if (video.getVideoId() == null || hasText(request.getThumbnailName())) video.setThumbnailName(request.getThumbnailName());
        if (video.getVideoId() == null || hasText(request.getBannerName())) video.setBannerName(request.getBannerName());
        if (video.getVideoId() == null || hasText(request.getVideoUrl())) video.setVideoUrl(request.getVideoUrl());
        video.setTrailerUrl(request.getTrailerUrl());
        video.setStatus(request.getStatus() == null ? ContentStatus.DRAFT : request.getStatus());
        return video;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String requireMediaUrl(String value) {
        if (!hasText(value)) throw new ApiException("No media file is attached to this title");
        return value;
    }

    private void saveVideoCategories(Integer videoId, List<Integer> categoryIds) {
        if (categoryIds == null) {
            return;
        }
        for (Integer categoryId : categoryIds) {
            if (!categoryRepository.existsById(categoryId)) {
                throw new ApiException("Category not found: " + categoryId);
            }
            VideoCategory videoCategory = new VideoCategory();
            videoCategory.setVideoId(videoId);
            videoCategory.setCategoryId(categoryId);
            videoCategoryRepository.save(videoCategory);
        }
    }
}
