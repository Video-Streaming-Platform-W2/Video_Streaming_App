package com.videostreaming.service;

import com.videostreaming.entity.AgeRating;
import com.videostreaming.entity.UserProfile;
import com.videostreaming.entity.Video;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class ContentAccessService {

    public boolean canAccess(AgeRating profileRating, AgeRating videoRating) {
        if (profileRating == null || videoRating == null) {
            return false;
        }
        if (profileRating == AgeRating.ALL || videoRating == AgeRating.ALL) {
            return true;
        }
        return switch (profileRating) {
            case KIDS -> videoRating == AgeRating.KIDS;
            case TEEN -> videoRating == AgeRating.KIDS || videoRating == AgeRating.TEEN;
            case ADULT -> true;
            case ALL -> true;
        };
    }

    public boolean canAccess(UserProfile profile, Video video) {
        return profile != null && video != null
                && canAccess(profile.getAgeRatingPreference(), video.getAgeRating());
    }

    public void requireAccess(UserProfile profile, Video video) {
        if (!canAccess(profile, video)) {
            throw new AccessDeniedException("This content is not available for the selected profile");
        }
    }

    public List<Video> filterAccessible(UserProfile profile, List<Video> videos) {
        return videos.stream().filter(video -> canAccess(profile, video)).toList();
    }
}
