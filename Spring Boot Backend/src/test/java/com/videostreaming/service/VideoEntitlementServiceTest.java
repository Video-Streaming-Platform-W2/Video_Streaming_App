package com.videostreaming.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.videostreaming.entity.AgeRating;
import com.videostreaming.entity.SubscriptionPlan;
import com.videostreaming.entity.UserProfile;
import com.videostreaming.entity.Video;
import com.videostreaming.entity.VideoAccessLevel;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

@ExtendWith(MockitoExtension.class)
class VideoEntitlementServiceTest {

    @Mock private SubscriptionService subscriptionService;
    @Mock private Authentication authentication;
    private VideoEntitlementService service;
    private UserProfile adultProfile;

    @BeforeEach
    void setUp() {
        service = new VideoEntitlementService(new ContentAccessService(), subscriptionService);
        adultProfile = new UserProfile();
        adultProfile.setAgeRatingPreference(AgeRating.ADULT);
    }

    @Test
    void freeVideoDoesNotRequirePaidPlan() {
        assertDoesNotThrow(() -> service.requireVideoAccess(adultProfile,
                video(VideoAccessLevel.FREE, AgeRating.ALL), authentication));
    }

    @Test
    void eliteAndPremiumRequireActivePlan() {
        when(subscriptionService.activePlanOptional(authentication)).thenReturn(Optional.empty());
        assertThrows(AccessDeniedException.class, () -> service.requireVideoAccess(adultProfile,
                video(VideoAccessLevel.ELITE, AgeRating.ALL), authentication));
        assertThrows(AccessDeniedException.class, () -> service.requireVideoAccess(adultProfile,
                video(VideoAccessLevel.PREMIUM, AgeRating.ALL), authentication));
    }

    @Test
    void freeOnlyPlanCannotWatchEliteOrPremium() {
        when(subscriptionService.activePlanOptional(authentication)).thenReturn(Optional.of(plan(VideoAccessLevel.FREE)));
        assertFalse(service.canAccessVideo(adultProfile, video(VideoAccessLevel.ELITE, AgeRating.ALL), authentication));
        assertFalse(service.canAccessVideo(adultProfile, video(VideoAccessLevel.PREMIUM, AgeRating.ALL), authentication));
    }

    @Test
    void elitePlanWatchesFreeAndElite() {
        when(subscriptionService.activePlanOptional(authentication))
                .thenReturn(Optional.of(plan(VideoAccessLevel.FREE, VideoAccessLevel.ELITE)));
        assertTrue(service.canAccessVideo(adultProfile, video(VideoAccessLevel.FREE, AgeRating.ALL), authentication));
        assertTrue(service.canAccessVideo(adultProfile, video(VideoAccessLevel.ELITE, AgeRating.ALL), authentication));
    }

    @Test
    void premiumPermissionIsNotAnImplicitEliteHierarchy() {
        when(subscriptionService.activePlanOptional(authentication))
                .thenReturn(Optional.of(plan(VideoAccessLevel.FREE, VideoAccessLevel.PREMIUM)));
        assertTrue(service.canAccessVideo(adultProfile, video(VideoAccessLevel.PREMIUM, AgeRating.ALL), authentication));
        assertFalse(service.canAccessVideo(adultProfile, video(VideoAccessLevel.ELITE, AgeRating.ALL), authentication));
    }

    @Test
    void ageRestrictionStillAppliesBeforePlanPermission() {
        UserProfile kids = new UserProfile();
        kids.setAgeRatingPreference(AgeRating.KIDS);
        assertThrows(AccessDeniedException.class, () -> service.requireVideoAccess(kids,
                video(VideoAccessLevel.PREMIUM, AgeRating.ADULT), authentication));
    }

    private Video video(VideoAccessLevel level, AgeRating rating) {
        Video video = new Video();
        video.setAccessLevel(level);
        video.setAgeRating(rating);
        return video;
    }

    private SubscriptionPlan plan(VideoAccessLevel... levels) {
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setAllowedVideoLevels(Set.of(levels));
        return plan;
    }
}
