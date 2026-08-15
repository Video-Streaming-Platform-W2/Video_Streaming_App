package com.videostreaming.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.videostreaming.dto.RecommendationDto;
import com.videostreaming.entity.*;
import com.videostreaming.repository.*;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {
    @Mock private VideoRepository videoRepository;
    @Mock private VideoCategoryRepository videoCategoryRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private WatchHistoryRepository watchHistoryRepository;
    @Mock private WatchlistRepository watchlistRepository;
    @Mock private VideoLikeRepository likeRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private SearchHistoryRepository searchHistoryRepository;
    @Mock private UserService userService;
    @Mock private SubscriptionService subscriptionService;
    @Mock private Authentication authentication;

    private RecommendationService service;

    @BeforeEach
    void setUp() {
        ContentAccessService accessService = new ContentAccessService();
        VideoEntitlementService entitlementService = new VideoEntitlementService(accessService, subscriptionService);
        service = new RecommendationService(videoRepository, videoCategoryRepository, categoryRepository,
                watchHistoryRepository, watchlistRepository, likeRepository, reviewRepository,
                searchHistoryRepository, userService, accessService, entitlementService, subscriptionService);
    }

    @Test
    void kidsProfileReceivesOnlyAllowedContent() {
        UserProfile profile = profile(AgeRating.KIDS, "Hindi");
        List<RecommendationDto> result = execute(profile,
                List.of(video(1, "Kids", AgeRating.KIDS), video(2, "Adult", AgeRating.ADULT)),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                Optional.empty(), 20);
        assertEquals(List.of(1), result.stream().map(RecommendationDto::videoId).toList());
    }

    @Test
    void teenProfileDoesNotReceiveAdultContent() {
        UserProfile profile = profile(AgeRating.TEEN, "English");
        List<RecommendationDto> result = execute(profile,
                List.of(video(1, "Teen", AgeRating.TEEN), video(2, "Adult", AgeRating.ADULT)),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                Optional.empty(), 20);
        assertEquals(1, result.size());
        assertEquals(AgeRating.TEEN, result.get(0).ageRating());
    }

    @Test
    void subscriptionIneligibleAndUnpublishedContentAreExcluded() {
        UserProfile profile = profile(AgeRating.ALL, "English");
        Video premium = video(1, "Premium", AgeRating.ALL);
        premium.setAccessLevel(VideoAccessLevel.PREMIUM);
        Video draft = video(2, "Draft", AgeRating.ALL);
        draft.setStatus(ContentStatus.DRAFT);
        Video free = video(3, "Free", AgeRating.ALL);
        List<RecommendationDto> result = execute(profile, List.of(premium, draft, free),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                Optional.empty(), 20);
        assertEquals(List.of(3), result.stream().map(RecommendationDto::videoId).toList());
    }

    @Test
    void likedCompletedWatchlistAndHighReviewCategoriesIncreaseRanking() {
        UserProfile profile = profile(AgeRating.ALL, "");
        Video preferred = video(1, "Preferred", AgeRating.ALL);
        Video neutral = video(2, "Neutral", AgeRating.ALL);
        Video source = video(99, "Source", AgeRating.ALL);
        source.setStatus(ContentStatus.DRAFT);
        Category action = category(10, "Action");
        Category comedy = category(20, "Comedy");
        List<VideoCategory> mappings = List.of(mapping(1, 10), mapping(2, 20), mapping(99, 10));
        List<WatchHistory> history = List.of(history(99, true));
        List<Watchlist> watchlist = List.of(watchlist(99));
        List<VideoLike> likes = List.of(like(99, true));
        List<Review> reviews = List.of(review(99, 5));

        List<RecommendationDto> result = execute(profile, List.of(preferred, neutral),
                List.of(source), mappings, List.of(action, comedy), history, watchlist, likes, reviews,
                List.of(), Optional.empty(), 20);

        assertEquals(1, result.get(0).videoId());
        assertTrue(result.get(0).score() > result.get(1).score());
        assertTrue(result.get(0).reason().contains("liked"));
        assertEquals(List.of("Action"), result.get(0).matchedCategories());
    }

    @Test
    void searchHistoryInfluencesRanking() {
        UserProfile profile = profile(AgeRating.ALL, "");
        Video match = video(1, "Space Mission", AgeRating.ALL);
        Video other = video(2, "Cooking School", AgeRating.ALL);
        List<RecommendationDto> result = execute(profile, List.of(match, other), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(search("space")), Optional.empty(), 20);
        assertEquals(1, result.get(0).videoId());
        assertEquals("Matches your recent searches", result.get(0).reason());
    }

    @Test
    void completedVideoIsNotRecommendedAgain() {
        UserProfile profile = profile(AgeRating.ALL, "");
        Video completed = video(1, "Completed", AgeRating.ALL);
        Video fresh = video(2, "Fresh", AgeRating.ALL);
        List<RecommendationDto> result = execute(profile, List.of(completed, fresh), List.of(), List.of(), List.of(),
                List.of(history(1, true)), List.of(), List.of(), List.of(), List.of(), Optional.empty(), 20);
        assertEquals(List.of(2), result.stream().map(RecommendationDto::videoId).toList());
    }

    @Test
    void newProfileGetsSortedFallbackWithReasonsAndLimit() {
        UserProfile profile = profile(AgeRating.ALL, "Hindi");
        Video hindi = video(1, "Hindi Title", AgeRating.ALL);
        hindi.setLanguage("Hindi");
        Video english = video(2, "English Title", AgeRating.ALL);
        english.setLanguage("English");
        List<RecommendationDto> result = execute(profile, List.of(english, hindi), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), Optional.empty(), 1);
        assertEquals(1, result.size());
        assertEquals(1, result.get(0).videoId());
        assertFalse(result.get(0).reason().isBlank());
    }

    @Test
    void unlikeRowsAreIgnored() {
        UserProfile profile = profile(AgeRating.ALL, "");
        Video actionVideo = video(1, "Action", AgeRating.ALL);
        Video comedyVideo = video(2, "Comedy", AgeRating.ALL);
        Category action = category(10, "Action");
        VideoLike unlike = like(1, false);
        List<RecommendationDto> result = execute(profile, List.of(actionVideo, comedyVideo), List.of(),
                List.of(mapping(1, 10)), List.of(action), List.of(), List.of(), List.of(unlike), List.of(),
                List.of(), Optional.empty(), 20);
        assertEquals(0, result.stream().filter(item -> item.videoId() == 1).findFirst().orElseThrow().score());
    }

    @Test
    void resultsAreUniqueAndDiversityCapsOnePrimaryCategoryAtFive() {
        UserProfile profile = profile(AgeRating.ALL, "");
        Category category = category(10, "Action");
        List<Video> videos = new ArrayList<>();
        List<VideoCategory> mappings = new ArrayList<>();
        for (int id = 1; id <= 8; id++) {
            videos.add(video(id, "Title " + id, AgeRating.ALL));
            mappings.add(mapping(id, 10));
        }
        List<RecommendationDto> result = execute(profile, videos, List.of(), mappings, List.of(category), List.of(),
                List.of(), List.of(), List.of(), List.of(), Optional.empty(), 20);
        assertEquals(5, result.size());
        assertEquals(5, result.stream().map(RecommendationDto::videoId).distinct().count());
    }

    @Test
    void profileSwitchChangesLanguageRanking() {
        Video hindi = video(1, "Hindi", AgeRating.ALL);
        hindi.setLanguage("Hindi");
        Video english = video(2, "English", AgeRating.ALL);
        english.setLanguage("English");
        List<RecommendationDto> hindiResult = execute(profile(AgeRating.ALL, "Hindi"), List.of(hindi, english),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                Optional.empty(), 20);
        List<RecommendationDto> englishResult = execute(profile(AgeRating.ALL, "English"), List.of(hindi, english),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                Optional.empty(), 20);
        assertEquals(1, hindiResult.get(0).videoId());
        assertEquals(2, englishResult.get(0).videoId());
    }

    @Test
    void anotherUsersProfileIsRejectedBeforeDataLoading() {
        when(userService.verifyProfileOwner(3, authentication))
                .thenThrow(new AccessDeniedException("Profile does not belong to logged in user"));
        assertThrows(AccessDeniedException.class, () -> service.getRecommendations(3, authentication, 20));
    }

    private List<RecommendationDto> execute(UserProfile profile, List<Video> candidates, List<Video> extraVideos,
                                            List<VideoCategory> mappings, List<Category> categories,
                                            List<WatchHistory> history, List<Watchlist> watchlist,
                                            List<VideoLike> likes, List<Review> reviews,
                                            List<SearchHistory> searches, Optional<SubscriptionPlan> plan,
                                            int limit) {
        when(userService.verifyProfileOwner(3, authentication)).thenReturn(profile);
        when(videoRepository.findByStatus(ContentStatus.PUBLISHED)).thenReturn(candidates);
        when(watchHistoryRepository.findByProfileIdOrderByLastWatchedAtDesc(3)).thenReturn(history);
        when(watchlistRepository.findByProfileId(3)).thenReturn(watchlist);
        when(likeRepository.findByProfileId(3)).thenReturn(likes);
        when(reviewRepository.findByProfileIdAndStatus(3, ReviewStatus.VISIBLE)).thenReturn(reviews);
        when(searchHistoryRepository.findByProfileIdOrderBySearchedAtDesc(3)).thenReturn(searches);
        List<Video> allVideos = new ArrayList<>(candidates);
        allVideos.addAll(extraVideos);
        when(videoRepository.findAllById(any())).thenReturn(allVideos);
        when(videoCategoryRepository.findByVideoIdIn(any())).thenReturn(mappings);
        when(categoryRepository.findAllById(any())).thenReturn(categories);
        when(reviewRepository.findByStatus(ReviewStatus.VISIBLE)).thenReturn(reviews);
        when(likeRepository.findByLiked(true)).thenReturn(likes.stream()
                .filter(item -> Boolean.TRUE.equals(item.getLiked())).toList());
        when(subscriptionService.activePlanOptional(authentication)).thenReturn(plan);
        return service.getRecommendations(3, authentication, limit);
    }

    private UserProfile profile(AgeRating rating, String language) {
        UserProfile profile = new UserProfile();
        profile.setProfileId(3);
        profile.setUserId(7);
        profile.setAgeRatingPreference(rating);
        profile.setLanguagePreference(language);
        return profile;
    }

    private Video video(int id, String title, AgeRating rating) {
        Video video = new Video();
        video.setVideoId(id);
        video.setTitle(title);
        video.setDescription(title);
        video.setContentType(ContentType.MOVIE);
        video.setLanguage("English");
        video.setAgeRating(rating);
        video.setAccessLevel(VideoAccessLevel.FREE);
        video.setStatus(ContentStatus.PUBLISHED);
        return video;
    }

    private Category category(int id, String name) {
        Category category = new Category();
        category.setCategoryId(id);
        category.setCategoryName(name);
        category.setStatus(CommonStatus.ACTIVE);
        return category;
    }

    private VideoCategory mapping(int videoId, int categoryId) {
        VideoCategory mapping = new VideoCategory();
        mapping.setVideoId(videoId);
        mapping.setCategoryId(categoryId);
        return mapping;
    }

    private WatchHistory history(int videoId, boolean completed) {
        WatchHistory history = new WatchHistory();
        history.setProfileId(3);
        history.setVideoId(videoId);
        history.setCompleted(completed);
        history.setWatchedSeconds(completed ? 100 : 20);
        history.setTotalSeconds(100);
        return history;
    }

    private Watchlist watchlist(int videoId) {
        Watchlist item = new Watchlist();
        item.setProfileId(3);
        item.setVideoId(videoId);
        return item;
    }

    private VideoLike like(int videoId, boolean liked) {
        VideoLike like = new VideoLike();
        like.setProfileId(3);
        like.setVideoId(videoId);
        like.setLiked(liked);
        return like;
    }

    private Review review(int videoId, int rating) {
        Review review = new Review();
        review.setProfileId(3);
        review.setVideoId(videoId);
        review.setRating(rating);
        review.setStatus(ReviewStatus.VISIBLE);
        return review;
    }

    private SearchHistory search(String text) {
        SearchHistory search = new SearchHistory();
        search.setProfileId(3);
        search.setSearchText(text);
        return search;
    }
}
