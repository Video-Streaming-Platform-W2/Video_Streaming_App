package com.videostreaming.service;

import com.videostreaming.entity.SubscriptionPlan;
import com.videostreaming.entity.UserProfile;
import com.videostreaming.entity.Video;
import com.videostreaming.entity.VideoAccessLevel;
import java.util.Optional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class VideoEntitlementService {

    private final ContentAccessService contentAccessService;
    private final SubscriptionService subscriptionService;

    public VideoEntitlementService(ContentAccessService contentAccessService,
                                   SubscriptionService subscriptionService) {
        this.contentAccessService = contentAccessService;
        this.subscriptionService = subscriptionService;
    }

    public boolean canAccessVideo(UserProfile profile, Video video, Authentication authentication) {
        if (!contentAccessService.canAccess(profile, video)) {
            return false;
        }
        VideoAccessLevel level = video.getAccessLevel() == null
                ? VideoAccessLevel.FREE
                : video.getAccessLevel();
        if (level == VideoAccessLevel.FREE) {
            return true;
        }
        return subscriptionService.activePlanOptional(authentication)
                .map(plan -> planAllowsLevel(plan, level))
                .orElse(false);
    }

    public void requireVideoAccess(UserProfile profile, Video video, Authentication authentication) {
        contentAccessService.requireAccess(profile, video);
        VideoAccessLevel level = video.getAccessLevel() == null
                ? VideoAccessLevel.FREE
                : video.getAccessLevel();
        if (level == VideoAccessLevel.FREE) {
            return;
        }
        Optional<SubscriptionPlan> plan = subscriptionService.activePlanOptional(authentication);
        if (plan.isEmpty() || !planAllowsLevel(plan.get(), level)) {
            throw new AccessDeniedException(
                    "This video is not included in your current subscription plan.");
        }
    }

    public boolean planAllowsLevel(SubscriptionPlan plan, VideoAccessLevel level) {
        return level == VideoAccessLevel.FREE
                || plan != null && plan.getAllowedVideoLevels() != null
                && plan.getAllowedVideoLevels().contains(level);
    }
}
