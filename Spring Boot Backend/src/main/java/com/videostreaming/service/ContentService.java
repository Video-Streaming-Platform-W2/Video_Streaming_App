package com.videostreaming.service;

import com.videostreaming.dto.ReviewResponse;
import com.videostreaming.entity.*;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.*;
import java.util.Map;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class ContentService {

    private final VideoRepository videoRepository;
    private final CategoryRepository categoryRepository;
    private final VideoCategoryRepository videoCategoryRepository;
    private final SeasonRepository seasonRepository;
    private final EpisodeRepository episodeRepository;
    private final ReviewRepository reviewRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserService userService;
    private final ContentAccessService contentAccessService;
    private final VideoEntitlementService entitlementService;

    public ContentService(VideoRepository videoRepository, CategoryRepository categoryRepository,
                          VideoCategoryRepository videoCategoryRepository, SeasonRepository seasonRepository,
                          EpisodeRepository episodeRepository, ReviewRepository reviewRepository,
                          UserProfileRepository userProfileRepository, UserService userService,
                          ContentAccessService contentAccessService,
                          VideoEntitlementService entitlementService) {
        this.videoRepository = videoRepository;
        this.categoryRepository = categoryRepository;
        this.videoCategoryRepository = videoCategoryRepository;
        this.seasonRepository = seasonRepository;
        this.episodeRepository = episodeRepository;
        this.reviewRepository = reviewRepository;
        this.userProfileRepository = userProfileRepository;
        this.userService = userService;
        this.contentAccessService = contentAccessService;
        this.entitlementService = entitlementService;
    }

    public List<Video> publishedVideos(Integer profileId, Authentication authentication) {
        UserProfile profile = verifiedProfile(profileId, authentication);
        return filterForProfile(profile, videoRepository.findByStatus(ContentStatus.PUBLISHED));
    }

    public List<Video> searchVideos(String query, Integer profileId, Authentication authentication) {
        if (query == null || query.isBlank()) {
            throw new ApiException("Search query is required");
        }
        UserProfile profile = verifiedProfile(profileId, authentication);
        return filterForProfile(profile,
                videoRepository.findByTitleContainingIgnoreCaseAndStatus(query, ContentStatus.PUBLISHED));
    }

    public List<Video> videosByType(ContentType contentType, Integer profileId, Authentication authentication) {
        UserProfile profile = verifiedProfile(profileId, authentication);
        return filterForProfile(profile,
                videoRepository.findByContentTypeAndStatus(contentType, ContentStatus.PUBLISHED));
    }

    public List<Video> videosByCategory(Integer categoryId, Integer profileId, Authentication authentication) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new ApiException("Category not found");
        }
        UserProfile profile = verifiedProfile(profileId, authentication);
        List<Integer> videoIds = videoCategoryRepository.findByCategoryId(categoryId).stream()
                .map(VideoCategory::getVideoId)
                .toList();
        List<Video> published = videoRepository.findAllById(videoIds).stream()
                .filter(video -> video.getStatus() == ContentStatus.PUBLISHED)
                .toList();
        return filterForProfile(profile, published);
    }

    public Video videoDetails(Integer videoId, Integer profileId, Authentication authentication) {
        UserProfile profile = verifiedProfile(profileId, authentication);
        return requireAvailableVideo(videoId, profile, authentication);
    }

    public List<Category> categories() {
        return categoryRepository.findByStatus(CommonStatus.ACTIVE);
    }

    public List<VideoCategory> videoCategories(Integer videoId, Integer profileId,
                                               Authentication authentication) {
        videoDetails(videoId, profileId, authentication);
        return videoCategoryRepository.findByVideoId(videoId);
    }

    public List<Season> seasons(Integer videoId, Integer profileId, Authentication authentication) {
        videoDetails(videoId, profileId, authentication);
        return seasonRepository.findByVideoIdAndStatus(videoId, CommonStatus.ACTIVE);
    }

    public List<Episode> episodes(Integer seasonId, Integer profileId, Authentication authentication) {
        UserProfile profile = verifiedProfile(profileId, authentication);
        Season season = seasonRepository.findById(seasonId)
                .orElseThrow(() -> new ApiException("Season not found"));
        requireAvailableVideo(season.getVideoId(), profile, authentication);
        return episodeRepository.findBySeasonIdAndStatus(seasonId, ContentStatus.PUBLISHED);
    }

    public List<ReviewResponse> reviews(Integer videoId, Integer profileId, Authentication authentication) {
        videoDetails(videoId, profileId, authentication);
        List<Review> reviews = reviewRepository.findByVideoIdAndStatus(videoId, ReviewStatus.VISIBLE);
        Map<Integer, UserProfile> profiles = userProfileRepository.findAllById(
                        reviews.stream().map(Review::getProfileId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(UserProfile::getProfileId, Function.identity()));
        return reviews.stream()
                .map(review -> new ReviewResponse(review,
                        profiles.containsKey(review.getProfileId())
                                ? profiles.get(review.getProfileId()).getDisplayName()
                                : "Viewer"))
                .toList();
    }

    public Video requireAccessiblePublishedMedia(String fileName, Integer profileId,
                                                 Authentication authentication) {
        UserProfile profile = verifiedProfile(profileId, authentication);
        String mediaUrl = "/api/user/media/" + fileName;
        Video directVideo = videoRepository.findByVideoUrlAndStatus(mediaUrl, ContentStatus.PUBLISHED)
                .orElse(null);
        if (directVideo != null) {
            requireProfileAccess(profile, directVideo, authentication);
            return directVideo;
        }

        Episode episode = episodeRepository.findByVideoUrlAndStatus(mediaUrl, ContentStatus.PUBLISHED)
                .orElseThrow(() -> new ApiException("Media is not attached to published content"));
        Season season = seasonRepository.findById(episode.getSeasonId())
                .orElseThrow(() -> new ApiException("Season not found for media"));
        return requireAvailableVideo(season.getVideoId(), profile, authentication);
    }

    private UserProfile verifiedProfile(Integer profileId, Authentication authentication) {
        if (isAdmin(authentication)) {
            return null;
        }
        if (profileId == null) {
            throw new ApiException("X-Profile-Id header is required");
        }
        return userService.verifyProfileOwner(profileId, authentication);
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    private List<Video> filterForProfile(UserProfile profile, List<Video> videos) {
        return profile == null ? videos : contentAccessService.filterAccessible(profile, videos);
    }

    private Video requireAvailableVideo(Integer videoId, UserProfile profile, Authentication authentication) {
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ApiException("Video not found"));
        if (video.getStatus() != ContentStatus.PUBLISHED) {
            throw new ApiException("Video is not available");
        }
        requireProfileAccess(profile, video, authentication);
        return video;
    }

    private void requireProfileAccess(UserProfile profile, Video video, Authentication authentication) {
        if (profile != null) {
            entitlementService.requireVideoAccess(profile, video, authentication);
        }
    }
}
