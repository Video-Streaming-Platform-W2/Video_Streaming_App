package com.videostreaming.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doAnswer;

import com.videostreaming.dto.ReviewRequest;
import com.videostreaming.dto.ShareRequest;
import com.videostreaming.dto.StreamingSessionRequest;
import com.videostreaming.dto.WatchProgressRequest;
import com.videostreaming.entity.*;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserActivityAgeAccessTest {

    @Mock private UserService userService;
    @Mock private SubscriptionService subscriptionService;
    @Spy private ContentAccessService contentAccessService = new ContentAccessService();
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
    @InjectMocks private UserActivityService activityService;

    private UserProfile kidsProfile;
    private Video kidsVideo;
    private Video adultVideo;

    @BeforeEach
    void setUp() {
        doAnswer(invocation -> {
            contentAccessService.requireAccess(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(entitlementService).requireVideoAccess(any(), any(), any());
        when(entitlementService.canAccessVideo(any(), any(), any())).thenAnswer(invocation ->
                contentAccessService.canAccess((UserProfile) invocation.getArgument(0),
                        (Video) invocation.getArgument(1)));
        kidsProfile = new UserProfile();
        kidsProfile.setProfileId(1);
        kidsProfile.setAgeRatingPreference(AgeRating.KIDS);
        kidsVideo = video(10, AgeRating.KIDS);
        adultVideo = video(20, AgeRating.ADULT);
    }

    @Test
    void rejectsAddingRestrictedVideoToWatchlist() {
        restrictedAdultVideo();
        assertThrows(AccessDeniedException.class,
                () -> activityService.addToWatchlist(1, adultVideo.getVideoId(), authentication));
        verify(watchlistRepository, never()).save(any());
    }

    @Test
    void omitsExistingRestrictedWatchlistRows() {
        ownedProfile();
        Watchlist allowed = watchlist(1, kidsVideo.getVideoId());
        Watchlist denied = watchlist(2, adultVideo.getVideoId());
        when(watchlistRepository.findByProfileId(1)).thenReturn(List.of(allowed, denied));
        when(videoRepository.findAllById(any())).thenReturn(List.of(kidsVideo, adultVideo));

        assertEquals(List.of(allowed), activityService.watchlist(1, authentication));
    }

    @Test
    void rejectsRestrictedWatchProgress() {
        restrictedAdultVideo();
        WatchProgressRequest request = new WatchProgressRequest();
        request.setVideoId(adultVideo.getVideoId());

        assertThrows(AccessDeniedException.class,
                () -> activityService.saveProgress(1, request, authentication));
    }

    @Test
    void omitsExistingRestrictedContinueWatchingRows() {
        ownedProfile();
        WatchHistory allowed = history(1, kidsVideo.getVideoId());
        WatchHistory denied = history(2, adultVideo.getVideoId());
        when(watchHistoryRepository.findByProfileIdOrderByLastWatchedAtDesc(1))
                .thenReturn(List.of(allowed, denied));
        when(videoRepository.findAllById(any())).thenReturn(List.of(kidsVideo, adultVideo));
        when(episodeRepository.findAllById(any())).thenReturn(List.of());
        when(seasonRepository.findAllById(any())).thenReturn(List.of());

        assertEquals(List.of(allowed), activityService.continueWatching(1, authentication));
    }

    @Test
    void rejectsLikeForRestrictedVideo() {
        restrictedAdultVideo();
        assertThrows(AccessDeniedException.class,
                () -> activityService.like(1, adultVideo.getVideoId(), authentication));
    }

    @Test
    void rejectsReviewForRestrictedVideo() {
        restrictedAdultVideo();
        ReviewRequest request = new ReviewRequest();
        request.setVideoId(adultVideo.getVideoId());
        request.setRating(5);

        assertThrows(AccessDeniedException.class,
                () -> activityService.review(1, request, authentication));
    }

    @Test
    void rejectsShareForRestrictedVideo() {
        restrictedAdultVideo();
        ShareRequest request = new ShareRequest();
        request.setVideoId(adultVideo.getVideoId());
        request.setPlatform("COPY_LINK");

        assertThrows(AccessDeniedException.class,
                () -> activityService.share(1, request, authentication));
    }

    @Test
    void rejectsStreamingSessionForRestrictedVideo() {
        restrictedAdultVideo();
        StreamingSessionRequest request = new StreamingSessionRequest();
        request.setVideoId(adultVideo.getVideoId());
        request.setDeviceName("Test browser");

        assertThrows(AccessDeniedException.class,
                () -> activityService.startStreaming(1, request, authentication, httpRequest));
        verify(sessionRepository, never()).save(any());
    }

    @Test
    void rejectsEpisodeThatDoesNotBelongToRequestedVideo() {
        ownedProfile();
        when(videoRepository.findById(kidsVideo.getVideoId())).thenReturn(Optional.of(kidsVideo));
        Episode episode = new Episode();
        episode.setEpisodeId(50);
        episode.setSeasonId(60);
        episode.setStatus(ContentStatus.PUBLISHED);
        Season season = new Season();
        season.setSeasonId(60);
        season.setVideoId(999);
        when(episodeRepository.findById(50)).thenReturn(Optional.of(episode));
        when(seasonRepository.findById(60)).thenReturn(Optional.of(season));
        WatchProgressRequest request = new WatchProgressRequest();
        request.setVideoId(kidsVideo.getVideoId());
        request.setEpisodeId(50);

        assertThrows(ApiException.class,
                () -> activityService.saveProgress(1, request, authentication));
    }

    @Test
    void unlikeRemainsAvailableForCleaningOldLike() {
        ownedProfile();
        VideoLike like = new VideoLike();
        like.setProfileId(1);
        like.setVideoId(adultVideo.getVideoId());
        like.setLiked(true);
        when(likeRepository.findByProfileIdAndVideoId(1, adultVideo.getVideoId()))
                .thenReturn(Optional.of(like));
        when(likeRepository.save(like)).thenReturn(like);

        assertEquals(false, activityService.unlike(1, adultVideo.getVideoId(), authentication).getLiked());
        verify(videoRepository, never()).findById(adultVideo.getVideoId());
    }

    @Test
    void returnsCurrentProfileLikeState() {
        ownedProfile();
        VideoLike like = new VideoLike();
        like.setProfileId(1);
        like.setVideoId(kidsVideo.getVideoId());
        like.setLiked(true);
        when(likeRepository.findByProfileIdAndVideoId(1, kidsVideo.getVideoId()))
                .thenReturn(Optional.of(like));

        assertEquals(true, activityService.isLiked(1, kidsVideo.getVideoId(), authentication));
        verify(userService).verifyProfileOwner(1, authentication);
    }

    @Test
    void returnsFalseWhenCurrentProfileHasNoLikeRow() {
        ownedProfile();
        when(likeRepository.findByProfileIdAndVideoId(1, kidsVideo.getVideoId()))
                .thenReturn(Optional.empty());

        assertEquals(false, activityService.isLiked(1, kidsVideo.getVideoId(), authentication));
    }

    private void ownedProfile() {
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(kidsProfile);
    }

    private void restrictedAdultVideo() {
        ownedProfile();
        when(videoRepository.findById(adultVideo.getVideoId())).thenReturn(Optional.of(adultVideo));
    }

    private Video video(int id, AgeRating rating) {
        Video video = new Video();
        video.setVideoId(id);
        video.setAgeRating(rating);
        video.setStatus(ContentStatus.PUBLISHED);
        return video;
    }

    private Watchlist watchlist(int id, int videoId) {
        Watchlist item = new Watchlist();
        item.setWatchlistId(id);
        item.setProfileId(1);
        item.setVideoId(videoId);
        return item;
    }

    private WatchHistory history(int id, int videoId) {
        WatchHistory item = new WatchHistory();
        item.setHistoryId(id);
        item.setProfileId(1);
        item.setVideoId(videoId);
        return item;
    }
}
