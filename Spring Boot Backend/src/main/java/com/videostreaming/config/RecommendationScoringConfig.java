package com.videostreaming.config;

public final class RecommendationScoringConfig {
    public static final int CATEGORY_LIKE_WEIGHT = 5;
    public static final int CATEGORY_HIGH_REVIEW_WEIGHT = 5;
    public static final int CATEGORY_COMPLETED_WEIGHT = 4;
    public static final int CATEGORY_WATCHLIST_WEIGHT = 4;
    public static final int LANGUAGE_PREFERENCE_WEIGHT = 3;
    public static final int FREQUENT_LANGUAGE_WEIGHT = 2;
    public static final int CONTENT_TYPE_WEIGHT = 3;
    public static final int SEARCH_MATCH_WEIGHT = 2;
    public static final int AVERAGE_RATING_WEIGHT = 2;
    public static final int POPULAR_LIKE_WEIGHT = 1;
    public static final int POPULAR_REVIEW_WEIGHT = 1;
    public static final int RECENT_CONTENT_WEIGHT = 1;
    public static final int WATCHLIST_ITEM_PENALTY = -1;
    public static final int LOW_REVIEW_CATEGORY_PENALTY = -1;
    public static final int MAX_PER_PRIMARY_CATEGORY = 5;
    public static final int DEFAULT_LIMIT = 20;
    public static final int MAX_LIMIT = 50;
    public static final int RECENT_SEARCH_LIMIT = 20;

    private RecommendationScoringConfig() {
    }
}
