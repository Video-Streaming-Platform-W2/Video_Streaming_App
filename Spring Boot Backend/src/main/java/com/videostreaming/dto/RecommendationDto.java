package com.videostreaming.dto;

import com.videostreaming.entity.AgeRating;
import com.videostreaming.entity.ContentType;
import com.videostreaming.entity.VideoAccessLevel;
import java.util.List;

public record RecommendationDto(
        Integer videoId,
        String title,
        String description,
        String thumbnailName,
        String bannerName,
        ContentType contentType,
        String language,
        AgeRating ageRating,
        VideoAccessLevel accessLevel,
        Integer releaseYear,
        int score,
        String reason,
        List<String> matchedCategories,
        boolean inWatchlist,
        int progressPercentage) {
}
