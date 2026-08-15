package com.videostreaming.service;

import static com.videostreaming.config.RecommendationScoringConfig.*;

import com.videostreaming.dto.RecommendationDto;
import com.videostreaming.entity.*;
import com.videostreaming.repository.*;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecommendationService {
    private final VideoRepository videoRepository;
    private final VideoCategoryRepository videoCategoryRepository;
    private final CategoryRepository categoryRepository;
    private final WatchHistoryRepository watchHistoryRepository;
    private final WatchlistRepository watchlistRepository;
    private final VideoLikeRepository likeRepository;
    private final ReviewRepository reviewRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final UserService userService;
    private final ContentAccessService contentAccessService;
    private final VideoEntitlementService entitlementService;
    private final SubscriptionService subscriptionService;

    public RecommendationService(VideoRepository videoRepository,
                                 VideoCategoryRepository videoCategoryRepository,
                                 CategoryRepository categoryRepository,
                                 WatchHistoryRepository watchHistoryRepository,
                                 WatchlistRepository watchlistRepository,
                                 VideoLikeRepository likeRepository,
                                 ReviewRepository reviewRepository,
                                 SearchHistoryRepository searchHistoryRepository,
                                 UserService userService,
                                 ContentAccessService contentAccessService,
                                 VideoEntitlementService entitlementService,
                                 SubscriptionService subscriptionService) {
        this.videoRepository = videoRepository;
        this.videoCategoryRepository = videoCategoryRepository;
        this.categoryRepository = categoryRepository;
        this.watchHistoryRepository = watchHistoryRepository;
        this.watchlistRepository = watchlistRepository;
        this.likeRepository = likeRepository;
        this.reviewRepository = reviewRepository;
        this.searchHistoryRepository = searchHistoryRepository;
        this.userService = userService;
        this.contentAccessService = contentAccessService;
        this.entitlementService = entitlementService;
        this.subscriptionService = subscriptionService;
    }

    @Transactional
    public List<RecommendationDto> getRecommendations(Integer profileId, Authentication authentication,
                                                       Integer requestedLimit) {
        UserProfile profile = userService.verifyProfileOwner(profileId, authentication);
        int limit = requestedLimit == null ? DEFAULT_LIMIT : Math.max(1, Math.min(requestedLimit, MAX_LIMIT));

        List<Video> candidates = videoRepository.findByStatus(ContentStatus.PUBLISHED).stream()
                .filter(video -> video.getStatus() == ContentStatus.PUBLISHED)
                .filter(this::hasUsableMetadata)
                .filter(video -> video.getContentType() != ContentType.TRAILER)
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        List<WatchHistory> history = watchHistoryRepository.findByProfileIdOrderByLastWatchedAtDesc(profileId);
        List<Watchlist> watchlist = watchlistRepository.findByProfileId(profileId);
        List<VideoLike> activeLikes = likeRepository.findByProfileId(profileId).stream()
                .filter(like -> Boolean.TRUE.equals(like.getLiked()))
                .toList();
        List<Review> profileReviews = reviewRepository.findByProfileIdAndStatus(profileId, ReviewStatus.VISIBLE);
        List<SearchHistory> searches = searchHistoryRepository.findByProfileIdOrderBySearchedAtDesc(profileId).stream()
                .limit(RECENT_SEARCH_LIMIT)
                .toList();

        Set<Integer> relatedVideoIds = new LinkedHashSet<>();
        candidates.forEach(video -> relatedVideoIds.add(video.getVideoId()));
        history.forEach(item -> relatedVideoIds.add(item.getVideoId()));
        watchlist.forEach(item -> relatedVideoIds.add(item.getVideoId()));
        activeLikes.forEach(item -> relatedVideoIds.add(item.getVideoId()));
        profileReviews.forEach(item -> relatedVideoIds.add(item.getVideoId()));

        Map<Integer, Video> videosById = videoRepository.findAllById(relatedVideoIds).stream()
                .collect(Collectors.toMap(Video::getVideoId, Function.identity()));
        Map<Integer, List<Integer>> categoryIdsByVideo = loadCategoryIds(relatedVideoIds);
        Set<Integer> allCategoryIds = categoryIdsByVideo.values().stream()
                .flatMap(Collection::stream)
                .collect(Collectors.toSet());
        Map<Integer, Category> activeCategories = categoryRepository.findAllById(allCategoryIds).stream()
                .filter(category -> category.getStatus() == CommonStatus.ACTIVE)
                .collect(Collectors.toMap(Category::getCategoryId, Function.identity()));

        PreferenceSummary preferences = buildPreferences(profile, history, watchlist, activeLikes, profileReviews,
                searches, videosById, categoryIdsByVideo, activeCategories);
        Map<Integer, ReviewStats> reviewStats = buildReviewStats();
        Map<Integer, Long> likeCounts = likeRepository.findByLiked(true).stream()
                .collect(Collectors.groupingBy(VideoLike::getVideoId, Collectors.counting()));
        Set<Integer> completedIds = history.stream()
                .filter(item -> Boolean.TRUE.equals(item.getCompleted()))
                .map(WatchHistory::getVideoId)
                .collect(Collectors.toSet());
        Map<Integer, Integer> progressByVideo = history.stream()
                .collect(Collectors.toMap(WatchHistory::getVideoId, this::progressPercentage, Math::max));
        Set<Integer> watchlistIds = watchlist.stream().map(Watchlist::getVideoId).collect(Collectors.toSet());
        Optional<SubscriptionPlan> activePlan = subscriptionService.activePlanOptional(authentication);

        List<ScoredRecommendation> scored = candidates.stream()
                .filter(video -> !completedIds.contains(video.getVideoId()))
                .filter(video -> contentAccessService.canAccess(profile, video))
                .filter(video -> video.getAccessLevel() == VideoAccessLevel.FREE
                        || activePlan.map(plan -> entitlementService.planAllowsLevel(plan, video.getAccessLevel()))
                                .orElse(false))
                .map(video -> score(video, profile, preferences, categoryIdsByVideo, activeCategories,
                        reviewStats.get(video.getVideoId()), likeCounts.getOrDefault(video.getVideoId(), 0L),
                        watchlistIds.contains(video.getVideoId()), progressByVideo.getOrDefault(video.getVideoId(), 0)))
                .sorted(Comparator.comparingInt(ScoredRecommendation::score).reversed()
                        .thenComparing(item -> item.video().getTitle(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(item -> item.video().getVideoId()))
                .toList();
        return diversify(scored, limit);
    }

    private Map<Integer, List<Integer>> loadCategoryIds(Set<Integer> videoIds) {
        Map<Integer, List<Integer>> result = new HashMap<>();
        videoCategoryRepository.findByVideoIdIn(videoIds).forEach(mapping -> result
                .computeIfAbsent(mapping.getVideoId(), ignored -> new ArrayList<>())
                .add(mapping.getCategoryId()));
        return result;
    }

    private PreferenceSummary buildPreferences(UserProfile profile, List<WatchHistory> history,
                                                List<Watchlist> watchlist, List<VideoLike> likes,
                                                List<Review> reviews, List<SearchHistory> searches,
                                                Map<Integer, Video> videosById,
                                                Map<Integer, List<Integer>> categoriesByVideo,
                                                Map<Integer, Category> activeCategories) {
        Map<Integer, Integer> categoryWeights = new HashMap<>();
        Set<Integer> likedCategories = new HashSet<>();
        Set<Integer> completedCategories = new HashSet<>();
        Set<Integer> watchlistCategories = new HashSet<>();
        Set<Integer> reviewedCategories = new HashSet<>();

        likes.forEach(like -> addCategorySignal(like.getVideoId(), CATEGORY_LIKE_WEIGHT, categoryWeights,
                likedCategories, categoriesByVideo, activeCategories));
        history.stream().filter(item -> Boolean.TRUE.equals(item.getCompleted())).forEach(item ->
                addCategorySignal(item.getVideoId(), CATEGORY_COMPLETED_WEIGHT, categoryWeights,
                        completedCategories, categoriesByVideo, activeCategories));
        watchlist.forEach(item -> addCategorySignal(item.getVideoId(), CATEGORY_WATCHLIST_WEIGHT, categoryWeights,
                watchlistCategories, categoriesByVideo, activeCategories));
        reviews.forEach(review -> {
            if (review.getRating() >= 4) {
                addCategorySignal(review.getVideoId(), CATEGORY_HIGH_REVIEW_WEIGHT, categoryWeights,
                        reviewedCategories, categoriesByVideo, activeCategories);
            } else if (review.getRating() <= 2) {
                addCategorySignal(review.getVideoId(), LOW_REVIEW_CATEGORY_PENALTY, categoryWeights,
                        new HashSet<>(), categoriesByVideo, activeCategories);
            }
        });

        ContentType preferredType = mostFrequent(history.stream()
                .map(item -> videosById.get(item.getVideoId()))
                .filter(Objects::nonNull)
                .map(Video::getContentType)
                .filter(Objects::nonNull)
                .toList());
        String watchedLanguage = Objects.toString(mostFrequent(history.stream()
                .map(item -> videosById.get(item.getVideoId()))
                .filter(Objects::nonNull)
                .map(Video::getLanguage)
                .filter(value -> value != null && !value.isBlank())
                .map(this::normalize)
                .toList()), "");
        List<String> searchTerms = searches.stream()
                .map(SearchHistory::getSearchText)
                .filter(value -> value != null && !value.isBlank())
                .map(this::normalize)
                .distinct()
                .toList();
        return new PreferenceSummary(categoryWeights, likedCategories, completedCategories, watchlistCategories,
                reviewedCategories, normalize(profile.getLanguagePreference()), watchedLanguage, preferredType,
                searchTerms);
    }

    private void addCategorySignal(Integer videoId, int weight, Map<Integer, Integer> weights,
                                   Set<Integer> sourceCategories,
                                   Map<Integer, List<Integer>> categoriesByVideo,
                                   Map<Integer, Category> activeCategories) {
        for (Integer categoryId : categoriesByVideo.getOrDefault(videoId, List.of())) {
            if (activeCategories.containsKey(categoryId)) {
                weights.merge(categoryId, weight, Integer::sum);
                sourceCategories.add(categoryId);
            }
        }
    }

    private Map<Integer, ReviewStats> buildReviewStats() {
        return reviewRepository.findByStatus(ReviewStatus.VISIBLE).stream()
                .collect(Collectors.groupingBy(Review::getVideoId,
                        Collectors.collectingAndThen(Collectors.toList(), values -> new ReviewStats(
                                values.stream().mapToInt(Review::getRating).average().orElse(0), values.size()))));
    }

    private ScoredRecommendation score(Video video, UserProfile profile, PreferenceSummary preferences,
                                       Map<Integer, List<Integer>> categoryIdsByVideo,
                                       Map<Integer, Category> activeCategories, ReviewStats reviewStats,
                                       long likeCount, boolean inWatchlist, int progress) {
        List<Integer> categoryIds = categoryIdsByVideo.getOrDefault(video.getVideoId(), List.of()).stream()
                .filter(activeCategories::containsKey)
                .distinct()
                .toList();
        int score = categoryIds.stream().mapToInt(id -> preferences.categoryWeights().getOrDefault(id, 0)).sum();
        boolean preferredLanguage = !preferences.profileLanguage().isBlank()
                && preferences.profileLanguage().equals(normalize(video.getLanguage()));
        if (preferredLanguage) score += LANGUAGE_PREFERENCE_WEIGHT;
        if (!preferences.watchedLanguage().isBlank()
                && preferences.watchedLanguage().equals(normalize(video.getLanguage()))) {
            score += FREQUENT_LANGUAGE_WEIGHT;
        }
        if (preferences.preferredType() != null && preferences.preferredType() == video.getContentType()) {
            score += CONTENT_TYPE_WEIGHT;
        }
        boolean searchMatch = preferences.searchTerms().stream().anyMatch(term -> searchableText(video, categoryIds,
                activeCategories).contains(term));
        if (searchMatch) score += SEARCH_MATCH_WEIGHT;
        if (reviewStats != null && reviewStats.average() >= 4.0) score += AVERAGE_RATING_WEIGHT;
        if (reviewStats != null && reviewStats.count() > 0) score += POPULAR_REVIEW_WEIGHT;
        if (likeCount > 0) score += POPULAR_LIKE_WEIGHT;
        if (isRecent(video)) score += RECENT_CONTENT_WEIGHT;
        if (inWatchlist) score += WATCHLIST_ITEM_PENALTY;

        List<String> matchedCategories = categoryIds.stream()
                .filter(id -> preferences.categoryWeights().getOrDefault(id, 0) > 0)
                .sorted(Comparator.comparingInt((Integer id) -> preferences.categoryWeights().getOrDefault(id, 0))
                        .reversed().thenComparing(id -> activeCategories.get(id).getCategoryName()))
                .map(id -> activeCategories.get(id).getCategoryName())
                .toList();
        String reason = reason(categoryIds, preferences, activeCategories, searchMatch, preferredLanguage,
                reviewStats, video);
        Integer primaryCategory = categoryIds.stream()
                .max(Comparator.comparingInt(id -> preferences.categoryWeights().getOrDefault(id, 0)))
                .orElse(null);
        return new ScoredRecommendation(video, score, reason, matchedCategories, inWatchlist, progress,
                primaryCategory);
    }

    private String reason(List<Integer> categoryIds, PreferenceSummary preferences,
                          Map<Integer, Category> categories, boolean searchMatch, boolean preferredLanguage,
                          ReviewStats reviews, Video video) {
        String category = firstMatchingCategory(categoryIds, preferences.likedCategories(), categories);
        if (category != null) return "Because you liked " + category + " titles";
        category = firstMatchingCategory(categoryIds, preferences.reviewedCategories(), categories);
        if (category != null) return "Because you rated " + category + " highly";
        category = firstMatchingCategory(categoryIds, preferences.completedCategories(), categories);
        if (category != null) return "Because you watched " + category + " titles";
        category = firstMatchingCategory(categoryIds, preferences.watchlistCategories(), categories);
        if (category != null) return "Similar to titles in your watchlist";
        if (searchMatch) return "Matches your recent searches";
        if (preferredLanguage) return "Popular in your preferred language";
        if (preferences.preferredType() == video.getContentType()) {
            return "Because you often watch " + video.getContentType().name().replace('_', ' ').toLowerCase(Locale.ROOT);
        }
        if (reviews != null && reviews.average() >= 4.0) return "Highly rated for your profile";
        if (isRecent(video)) return "Recently added for your profile";
        return "Popular for your profile";
    }

    private String firstMatchingCategory(List<Integer> candidateIds, Set<Integer> sourceIds,
                                         Map<Integer, Category> categories) {
        return candidateIds.stream().filter(sourceIds::contains).map(categories::get).filter(Objects::nonNull)
                .map(Category::getCategoryName).sorted(String.CASE_INSENSITIVE_ORDER).findFirst().orElse(null);
    }

    private List<RecommendationDto> diversify(List<ScoredRecommendation> scored, int limit) {
        Map<String, Integer> categoryCounts = new HashMap<>();
        List<RecommendationDto> result = new ArrayList<>();
        Set<Integer> included = new HashSet<>();
        for (ScoredRecommendation item : scored) {
            String categoryKey = item.primaryCategory() == null
                    ? "video:" + item.video().getVideoId()
                    : "category:" + item.primaryCategory();
            if (categoryCounts.getOrDefault(categoryKey, 0) >= MAX_PER_PRIMARY_CATEGORY
                    || !included.add(item.video().getVideoId())) {
                continue;
            }
            categoryCounts.merge(categoryKey, 1, Integer::sum);
            Video video = item.video();
            result.add(new RecommendationDto(video.getVideoId(), video.getTitle(), video.getDescription(),
                    video.getThumbnailName(), video.getBannerName(), video.getContentType(), video.getLanguage(),
                    video.getAgeRating(), video.getAccessLevel(), video.getReleaseYear(), item.score(), item.reason(),
                    item.matchedCategories(), item.inWatchlist(), item.progress()));
            if (result.size() == limit) break;
        }
        return result;
    }

    private String searchableText(Video video, List<Integer> categoryIds, Map<Integer, Category> categories) {
        String categoryText = categoryIds.stream().map(categories::get).filter(Objects::nonNull)
                .map(Category::getCategoryName).collect(Collectors.joining(" "));
        return normalize(String.join(" ", Objects.toString(video.getTitle(), ""),
                Objects.toString(video.getDescription(), ""), Objects.toString(video.getLanguage(), ""),
                video.getContentType().name(), categoryText));
    }

    private boolean hasUsableMetadata(Video video) {
        return video.getVideoId() != null && video.getTitle() != null && !video.getTitle().isBlank()
                && video.getContentType() != null && video.getAgeRating() != null && video.getAccessLevel() != null;
    }

    private boolean isRecent(Video video) {
        return video.getCreatedAt() != null && video.getCreatedAt().isAfter(LocalDateTime.now().minusDays(180))
                || video.getReleaseYear() != null && video.getReleaseYear() >= Year.now().getValue() - 1;
    }

    private int progressPercentage(WatchHistory history) {
        if (history.getTotalSeconds() == null || history.getTotalSeconds() <= 0
                || history.getWatchedSeconds() == null) return 0;
        return Math.max(0, Math.min(100,
                (int) Math.round(history.getWatchedSeconds() * 100.0 / history.getTotalSeconds())));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private <T> T mostFrequent(List<T> values) {
        return values.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting())).entrySet()
                .stream().max(Map.Entry.<T, Long>comparingByValue()
                        .thenComparing(entry -> entry.getKey().toString()))
                .map(Map.Entry::getKey).orElse(null);
    }

    private record PreferenceSummary(Map<Integer, Integer> categoryWeights, Set<Integer> likedCategories,
                                     Set<Integer> completedCategories, Set<Integer> watchlistCategories,
                                     Set<Integer> reviewedCategories, String profileLanguage,
                                     String watchedLanguage, ContentType preferredType, List<String> searchTerms) {
    }

    private record ReviewStats(double average, long count) {
    }

    private record ScoredRecommendation(Video video, int score, String reason, List<String> matchedCategories,
                                        boolean inWatchlist, int progress, Integer primaryCategory) {
    }
}
