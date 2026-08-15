package com.videostreaming.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.videostreaming.dto.StreamingSessionRequest;
import com.videostreaming.entity.AgeRating;
import com.videostreaming.entity.ContentStatus;
import com.videostreaming.entity.SessionStatus;
import com.videostreaming.entity.StreamingSession;
import com.videostreaming.entity.Subscription;
import com.videostreaming.entity.SubscriptionPlan;
import com.videostreaming.entity.UserProfile;
import com.videostreaming.entity.Video;
import com.videostreaming.entity.VideoAccessLevel;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StreamingSessionLimitTest {

    @Mock private UserService userService;
    @Mock private SubscriptionService subscriptionService;
    @Mock private VideoEntitlementService entitlementService;
    @Mock private VideoRepository videoRepository;
    @Mock private SeasonRepository seasonRepository;
    @Mock private EpisodeRepository episodeRepository;
    @Mock private WatchlistRepository watchlistRepository;
    @Mock private WatchHistoryRepository watchHistoryRepository;
    @Mock private VideoLikeRepository likeRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private SearchHistoryRepository searchHistoryRepository;
    @Mock private StreamingSessionRepository sessionRepository;
    @Mock private VideoShareRepository shareRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private Authentication authentication;
    @Mock private HttpServletRequest httpRequest;
    @InjectMocks private UserActivityService service;

    private UserProfile profileOne;
    private UserProfile profileTwo;
    private Video video;
    private Subscription subscription;
    private SubscriptionPlan plan;
    private final AtomicInteger ids = new AtomicInteger(20);

    @BeforeEach
    void setUp() {
        profileOne = profile(1);
        profileTwo = profile(2);
        video = new Video();
        video.setVideoId(10);
        video.setStatus(ContentStatus.PUBLISHED);
        video.setAgeRating(AgeRating.ALL);
        video.setAccessLevel(VideoAccessLevel.PREMIUM);
        subscription = new Subscription();
        subscription.setSubscriptionId(100);
        subscription.setPlanId(5);
        plan = new SubscriptionPlan();
        plan.setMaxScreens(4);

        when(userService.myProfiles(authentication)).thenReturn(List.of(profileOne, profileTwo));
        when(videoRepository.findById(10)).thenReturn(Optional.of(video));
        when(subscriptionService.activeSubscriptionOptional(authentication)).thenReturn(Optional.of(subscription));
        when(subscriptionService.lockSubscription(100)).thenReturn(subscription);
        when(subscriptionService.planFor(subscription)).thenReturn(plan);
        when(httpRequest.getRemoteAddr()).thenReturn("127.0.0.1");
        when(sessionRepository.findByProfileIdInAndDeviceIdAndSessionStatusOrderByLastActivityAtDesc(
                anyList(), any(), eq(SessionStatus.ACTIVE))).thenReturn(List.of());
        when(sessionRepository.save(any(StreamingSession.class))).thenAnswer(invocation -> {
            StreamingSession session = invocation.getArgument(0);
            if (session.getSessionId() == null) session.setSessionId(ids.incrementAndGet());
            return session;
        });
    }

    @Test
    void fourScreenPlanAllowsFirstFourDifferentDevices() {
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(profileOne);
        when(sessionRepository.countActiveDevices(eq(100), eq(SessionStatus.ACTIVE), any())).thenReturn(0L, 1L, 2L, 3L);
        for (int index = 1; index <= 4; index++) {
            StreamingSession session = service.startStreaming(1, request("device-" + index, 10), authentication, httpRequest);
            assertEquals("device-" + index, session.getDeviceId());
            assertEquals(100, session.getSubscriptionId());
        }
    }

    @Test
    void fifthDifferentDeviceIsRejected() {
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(profileOne);
        when(sessionRepository.countActiveDevices(eq(100), eq(SessionStatus.ACTIVE), any())).thenReturn(4L);
        ApiException error = assertThrows(ApiException.class,
                () -> service.startStreaming(1, request("device-5", 10), authentication, httpRequest));
        assertEquals("Your plan allows playback on up to 4 screens at the same time.", error.getMessage());
    }

    @Test
    void sameDeviceSwitchingProfilesReusesSession() {
        when(userService.verifyProfileOwner(2, authentication)).thenReturn(profileTwo);
        StreamingSession existing = activeSession(31, 1, 10, "browser-a", 100);
        when(sessionRepository.findByProfileIdInAndDeviceIdAndSessionStatusOrderByLastActivityAtDesc(
                anyList(), eq("browser-a"), eq(SessionStatus.ACTIVE))).thenReturn(List.of(existing));

        StreamingSession result = service.startStreaming(2, request("browser-a", 10), authentication, httpRequest);

        assertSame(existing, result);
        assertEquals(2, result.getProfileId());
        verify(sessionRepository, never()).countActiveDevices(any(), any(), any());
    }

    @Test
    void sameDeviceSwitchingVideosReusesSession() {
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(profileOne);
        Video secondVideo = new Video();
        secondVideo.setVideoId(11);
        secondVideo.setStatus(ContentStatus.PUBLISHED);
        secondVideo.setAccessLevel(VideoAccessLevel.PREMIUM);
        when(videoRepository.findById(11)).thenReturn(Optional.of(secondVideo));
        StreamingSession existing = activeSession(32, 1, 10, "browser-a", 100);
        when(sessionRepository.findByProfileIdInAndDeviceIdAndSessionStatusOrderByLastActivityAtDesc(
                anyList(), eq("browser-a"), eq(SessionStatus.ACTIVE))).thenReturn(List.of(existing));

        StreamingSession result = service.startStreaming(1, request("browser-a", 11), authentication, httpRequest);

        assertEquals(11, result.getVideoId());
        assertEquals(32, result.getSessionId());
    }

    @Test
    void staleSessionsAreExpiredBeforeCounting() {
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(profileOne);
        when(sessionRepository.countActiveDevices(eq(100), eq(SessionStatus.ACTIVE), any())).thenReturn(0L);
        service.startStreaming(1, request("browser-a", 10), authentication, httpRequest);
        verify(sessionRepository).expireStaleForSubscription(eq(100), eq(SessionStatus.ACTIVE),
                eq(SessionStatus.EXPIRED), any(LocalDateTime.class), any(LocalDateTime.class));
    }

    @Test
    void duplicateSameDeviceRowsAreCollapsed() {
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(profileOne);
        StreamingSession newest = activeSession(41, 1, 10, "browser-a", 100);
        StreamingSession duplicate = activeSession(40, 2, 10, "browser-a", 100);
        when(sessionRepository.findByProfileIdInAndDeviceIdAndSessionStatusOrderByLastActivityAtDesc(
                anyList(), eq("browser-a"), eq(SessionStatus.ACTIVE))).thenReturn(List.of(newest, duplicate));
        service.startStreaming(1, request("browser-a", 10), authentication, httpRequest);
        assertEquals(SessionStatus.ENDED, duplicate.getSessionStatus());
        assertEquals(SessionStatus.ACTIVE, newest.getSessionStatus());
    }

    @Test
    void endedSessionDoesNotFailWhenEndIsRetried() {
        StreamingSession ended = activeSession(50, 1, 10, "browser-a", 100);
        ended.setSessionStatus(SessionStatus.ENDED);
        when(sessionRepository.findById(50)).thenReturn(Optional.of(ended));
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(profileOne);
        assertEquals(SessionStatus.ENDED, service.endStreaming(50, authentication).getSessionStatus());
    }

    @Test
    void heartbeatRefreshesOnlyActiveSession() {
        StreamingSession active = activeSession(60, 1, 10, "browser-a", 100);
        LocalDateTime oldActivity = active.getLastActivityAt();
        when(sessionRepository.findById(60)).thenReturn(Optional.of(active));
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(profileOne);
        service.heartbeat(60, authentication);
        assertEquals(true, active.getLastActivityAt().isAfter(oldActivity));
        active.setSessionStatus(SessionStatus.EXPIRED);
        assertThrows(ApiException.class, () -> service.heartbeat(60, authentication));
    }

    @Test
    void protectedMediaRequiresMatchingActiveSession() {
        StreamingSession active = activeSession(70, 1, 10, "browser-a", 100);
        when(sessionRepository.findById(70)).thenReturn(Optional.of(active));
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(profileOne);
        assertSame(active, service.requireActiveMediaSession(70, 1, 10, authentication));
        assertThrows(AccessDeniedException.class,
                () -> service.requireActiveMediaSession(70, 2, 10, authentication));
    }

    @Test
    void staleSessionCannotFetchProtectedMedia() {
        StreamingSession stale = activeSession(71, 1, 10, "browser-a", 100);
        stale.setLastActivityAt(LocalDateTime.now().minusMinutes(3));
        when(sessionRepository.findById(71)).thenReturn(Optional.of(stale));
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(profileOne);
        assertThrows(AccessDeniedException.class,
                () -> service.requireActiveMediaSession(71, 1, 10, authentication));
        assertEquals(SessionStatus.EXPIRED, stale.getSessionStatus());
    }

    @Test
    void freePlaybackWithoutSubscriptionUsesOneDeviceLimit() {
        video.setAccessLevel(VideoAccessLevel.FREE);
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(profileOne);
        when(subscriptionService.activeSubscriptionOptional(authentication)).thenReturn(Optional.empty());
        when(sessionRepository.countActiveFreeDevices(anyList(), eq(SessionStatus.ACTIVE), any())).thenReturn(1L);
        assertThrows(ApiException.class,
                () -> service.startStreaming(1, request("second-free-device", 10), authentication, httpRequest));
    }

    private UserProfile profile(int id) {
        UserProfile profile = new UserProfile();
        profile.setProfileId(id);
        profile.setAgeRatingPreference(AgeRating.ADULT);
        return profile;
    }

    private StreamingSessionRequest request(String deviceId, int videoId) {
        StreamingSessionRequest request = new StreamingSessionRequest();
        request.setVideoId(videoId);
        request.setDeviceName("Test browser");
        request.setDeviceId(deviceId);
        return request;
    }

    private StreamingSession activeSession(int id, int profileId, int videoId,
                                           String deviceId, Integer subscriptionId) {
        StreamingSession session = new StreamingSession();
        session.setSessionId(id);
        session.setProfileId(profileId);
        session.setVideoId(videoId);
        session.setDeviceId(deviceId);
        session.setSubscriptionId(subscriptionId);
        session.setSessionStatus(SessionStatus.ACTIVE);
        session.setLastActivityAt(LocalDateTime.now().minusSeconds(10));
        return session;
    }
}
