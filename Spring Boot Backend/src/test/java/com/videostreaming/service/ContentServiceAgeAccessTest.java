package com.videostreaming.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doAnswer;

import com.videostreaming.entity.*;
import com.videostreaming.repository.*;
import com.videostreaming.exception.ApiException;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ContentServiceAgeAccessTest {

    @Mock private VideoRepository videoRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private VideoCategoryRepository videoCategoryRepository;
    @Mock private SeasonRepository seasonRepository;
    @Mock private EpisodeRepository episodeRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private UserService userService;
    @Mock private Authentication authentication;
    @Spy private ContentAccessService contentAccessService = new ContentAccessService();
    @Mock private VideoEntitlementService entitlementService;
    @InjectMocks private ContentService contentService;

    private UserProfile kidsProfile;
    private Video kidsVideo;
    private Video allVideo;
    private Video teenVideo;
    private Video adultVideo;

    @BeforeEach
    void setUp() {
        doAnswer(invocation -> {
            contentAccessService.requireAccess(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(entitlementService).requireVideoAccess(any(), any(), any());
        kidsProfile = profile(1, AgeRating.KIDS);
        kidsVideo = video(10, AgeRating.KIDS);
        allVideo = video(11, AgeRating.ALL);
        teenVideo = video(12, AgeRating.TEEN);
        adultVideo = video(13, AgeRating.ADULT);
    }

    @Test
    void filtersPublishedListing() {
        profileOwned();
        when(videoRepository.findByStatus(ContentStatus.PUBLISHED))
                .thenReturn(List.of(kidsVideo, allVideo, teenVideo, adultVideo));

        assertEquals(List.of(kidsVideo, allVideo), contentService.publishedVideos(1, authentication));
    }

    @Test
    void filtersSearchResults() {
        profileOwned();
        when(videoRepository.findByTitleContainingIgnoreCaseAndStatus("video", ContentStatus.PUBLISHED))
                .thenReturn(List.of(kidsVideo, adultVideo));

        assertEquals(List.of(kidsVideo), contentService.searchVideos("video", 1, authentication));
    }

    @Test
    void filtersContentTypeResults() {
        profileOwned();
        when(videoRepository.findByContentTypeAndStatus(ContentType.MOVIE, ContentStatus.PUBLISHED))
                .thenReturn(List.of(allVideo, teenVideo));

        assertEquals(List.of(allVideo), contentService.videosByType(ContentType.MOVIE, 1, authentication));
    }

    @Test
    void filtersCategoryResultsWithoutHidingCategory() {
        profileOwned();
        VideoCategory kidsLink = link(7, kidsVideo.getVideoId());
        VideoCategory adultLink = link(7, adultVideo.getVideoId());
        when(categoryRepository.existsById(7)).thenReturn(true);
        when(videoCategoryRepository.findByCategoryId(7)).thenReturn(List.of(kidsLink, adultLink));
        when(videoRepository.findAllById(any())).thenReturn(List.of(kidsVideo, adultVideo));

        assertEquals(List.of(kidsVideo), contentService.videosByCategory(7, 1, authentication));
    }

    @Test
    void deniesDirectRestrictedVideoDetails() {
        profileOwned();
        when(videoRepository.findById(adultVideo.getVideoId())).thenReturn(Optional.of(adultVideo));

        assertThrows(AccessDeniedException.class,
                () -> contentService.videoDetails(adultVideo.getVideoId(), 1, authentication));
    }

    @Test
    void unpublishedVideosRemainUnavailable() {
        kidsVideo.setStatus(ContentStatus.DRAFT);
        profileOwned();
        when(videoRepository.findById(kidsVideo.getVideoId())).thenReturn(Optional.of(kidsVideo));
        assertThrows(ApiException.class,
                () -> contentService.videoDetails(kidsVideo.getVideoId(), 1, authentication));
    }

    @Test
    void deniesRestrictedVideoCategories() {
        stubAdultVideo();
        assertThrows(AccessDeniedException.class,
                () -> contentService.videoCategories(adultVideo.getVideoId(), 1, authentication));
    }

    @Test
    void deniesRestrictedVideoReviews() {
        stubAdultVideo();
        assertThrows(AccessDeniedException.class,
                () -> contentService.reviews(adultVideo.getVideoId(), 1, authentication));
    }

    @Test
    void deniesRestrictedSeriesSeasons() {
        stubAdultVideo();
        assertThrows(AccessDeniedException.class,
                () -> contentService.seasons(adultVideo.getVideoId(), 1, authentication));
    }

    @Test
    void deniesEpisodesWhenParentSeriesIsRestricted() {
        profileOwned();
        Season season = season(30, adultVideo.getVideoId());
        when(seasonRepository.findById(season.getSeasonId())).thenReturn(Optional.of(season));
        when(videoRepository.findById(adultVideo.getVideoId())).thenReturn(Optional.of(adultVideo));

        assertThrows(AccessDeniedException.class,
                () -> contentService.episodes(season.getSeasonId(), 1, authentication));
    }

    @Test
    void deniesDirectRestrictedMovieMedia() {
        profileOwned();
        adultVideo.setVideoUrl("/api/user/media/adult.mp4");
        when(videoRepository.findByVideoUrlAndStatus(adultVideo.getVideoUrl(), ContentStatus.PUBLISHED))
                .thenReturn(Optional.of(adultVideo));

        assertThrows(AccessDeniedException.class,
                () -> contentService.requireAccessiblePublishedMedia("adult.mp4", 1, authentication));
    }

    @Test
    void deniesRestrictedEpisodeMediaUsingParentRating() {
        profileOwned();
        Episode episode = new Episode();
        episode.setEpisodeId(40);
        episode.setSeasonId(30);
        episode.setVideoUrl("/api/user/media/adult-episode.mp4");
        episode.setStatus(ContentStatus.PUBLISHED);
        Season season = season(30, adultVideo.getVideoId());
        when(videoRepository.findByVideoUrlAndStatus(episode.getVideoUrl(), ContentStatus.PUBLISHED))
                .thenReturn(Optional.empty());
        when(episodeRepository.findByVideoUrlAndStatus(episode.getVideoUrl(), ContentStatus.PUBLISHED))
                .thenReturn(Optional.of(episode));
        when(seasonRepository.findById(season.getSeasonId())).thenReturn(Optional.of(season));
        when(videoRepository.findById(adultVideo.getVideoId())).thenReturn(Optional.of(adultVideo));

        assertThrows(AccessDeniedException.class,
                () -> contentService.requireAccessiblePublishedMedia("adult-episode.mp4", 1, authentication));
    }

    @Test
    void verifiesProfileOwnershipForUserCatalogue() {
        AccessDeniedException denied = new AccessDeniedException("Profile does not belong to the logged in user");
        when(userService.verifyProfileOwner(99, authentication)).thenThrow(denied);

        assertThrows(AccessDeniedException.class, () -> contentService.publishedVideos(99, authentication));
        verify(userService).verifyProfileOwner(99, authentication);
    }

    @Test
    void keepsAdminCatalogueUnfilteredAndHeaderFree() {
        Authentication admin = new UsernamePasswordAuthenticationToken("admin", "",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        when(videoRepository.findByStatus(ContentStatus.PUBLISHED)).thenReturn(List.of(kidsVideo, adultVideo));

        assertEquals(List.of(kidsVideo, adultVideo), contentService.publishedVideos(null, admin));
    }

    private void profileOwned() {
        when(userService.verifyProfileOwner(1, authentication)).thenReturn(kidsProfile);
    }

    private void stubAdultVideo() {
        profileOwned();
        when(videoRepository.findById(adultVideo.getVideoId())).thenReturn(Optional.of(adultVideo));
    }

    private UserProfile profile(int id, AgeRating rating) {
        UserProfile profile = new UserProfile();
        profile.setProfileId(id);
        profile.setAgeRatingPreference(rating);
        return profile;
    }

    private Video video(int id, AgeRating rating) {
        Video video = new Video();
        video.setVideoId(id);
        video.setTitle(rating + " video");
        video.setAgeRating(rating);
        video.setContentType(ContentType.MOVIE);
        video.setStatus(ContentStatus.PUBLISHED);
        video.setVideoUrl("/api/user/media/" + id + ".mp4");
        return video;
    }

    private VideoCategory link(int categoryId, int videoId) {
        VideoCategory link = new VideoCategory();
        link.setCategoryId(categoryId);
        link.setVideoId(videoId);
        return link;
    }

    private Season season(int seasonId, int videoId) {
        Season season = new Season();
        season.setSeasonId(seasonId);
        season.setVideoId(videoId);
        season.setStatus(CommonStatus.ACTIVE);
        return season;
    }
}
