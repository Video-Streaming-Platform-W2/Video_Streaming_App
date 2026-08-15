package com.videostreaming.service;

import com.videostreaming.dto.*;
import com.videostreaming.entity.*;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserActivityService {

    private final UserService userService;
    private final SubscriptionService subscriptionService;
    private final VideoEntitlementService entitlementService;
    private final VideoRepository videoRepository;
    private final SeasonRepository seasonRepository;
    private final EpisodeRepository episodeRepository;
    private final WatchlistRepository watchlistRepository;
    private final WatchHistoryRepository watchHistoryRepository;
    private final VideoLikeRepository likeRepository;
    private final ReviewRepository reviewRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final StreamingSessionRepository sessionRepository;
    private final VideoShareRepository shareRepository;
    private final NotificationRepository notificationRepository;

    public UserActivityService(UserService userService, SubscriptionService subscriptionService,
                               VideoEntitlementService entitlementService,
                               VideoRepository videoRepository,
                               SeasonRepository seasonRepository, EpisodeRepository episodeRepository,
                               WatchlistRepository watchlistRepository,
                               WatchHistoryRepository watchHistoryRepository, VideoLikeRepository likeRepository,
                               ReviewRepository reviewRepository, SearchHistoryRepository searchHistoryRepository,
                               StreamingSessionRepository sessionRepository, VideoShareRepository shareRepository,
                               NotificationRepository notificationRepository) {
        this.userService = userService;
        this.subscriptionService = subscriptionService;
        this.entitlementService = entitlementService;
        this.videoRepository = videoRepository;
        this.seasonRepository = seasonRepository;
        this.episodeRepository = episodeRepository;
        this.watchlistRepository = watchlistRepository;
        this.watchHistoryRepository = watchHistoryRepository;
        this.likeRepository = likeRepository;
        this.reviewRepository = reviewRepository;
        this.searchHistoryRepository = searchHistoryRepository;
        this.sessionRepository = sessionRepository;
        this.shareRepository = shareRepository;
        this.notificationRepository = notificationRepository;
    }

    public Watchlist addToWatchlist(Integer profileId, Integer videoId, Authentication authentication) {
        UserProfile profile = userService.verifyProfileOwner(profileId, authentication);
        verifyAccessiblePublishedVideo(profile, videoId, authentication);
        return watchlistRepository.findByProfileIdAndVideoId(profileId, videoId).orElseGet(() -> {
            Watchlist item = new Watchlist();
            item.setProfileId(profileId);
            item.setVideoId(videoId);
            return watchlistRepository.save(item);
        });
    }

    public List<Watchlist> watchlist(Integer profileId, Authentication authentication) {
        UserProfile profile = userService.verifyProfileOwner(profileId, authentication);
        List<Watchlist> items = watchlistRepository.findByProfileId(profileId);
        Map<Integer, Video> videos = videosById(items.stream().map(Watchlist::getVideoId).toList());
        return items.stream()
                .filter(item -> isAccessiblePublishedVideo(profile, videos.get(item.getVideoId()), authentication))
                .toList();
    }

    @Transactional
    public void removeFromWatchlist(Integer profileId, Integer videoId, Authentication authentication) {
        userService.verifyProfileOwner(profileId, authentication);
        watchlistRepository.deleteByProfileIdAndVideoId(profileId, videoId);
    }

    public WatchHistory saveProgress(Integer profileId, WatchProgressRequest request, Authentication authentication) {
        UserProfile profile = userService.verifyProfileOwner(profileId, authentication);
        verifyAccessiblePublishedVideo(profile, request.getVideoId(), authentication);
        verifyEpisodeForVideo(request.getEpisodeId(), request.getVideoId());
        WatchHistory history = watchHistoryRepository
                .findByProfileIdAndVideoIdAndEpisodeId(profileId, request.getVideoId(), request.getEpisodeId())
                .orElseGet(WatchHistory::new);
        history.setProfileId(profileId);
        history.setVideoId(request.getVideoId());
        history.setEpisodeId(request.getEpisodeId());
        int watchedSeconds = request.getWatchedSeconds() == null ? 0 : request.getWatchedSeconds();
        int totalSeconds = request.getTotalSeconds() == null ? 0 : request.getTotalSeconds();
        history.setWatchedSeconds(watchedSeconds);
        history.setTotalSeconds(totalSeconds);
        history.setCompleted(totalSeconds > 0 && watchedSeconds >= totalSeconds * 0.9);
        return watchHistoryRepository.save(history);
    }

    public List<WatchHistory> continueWatching(Integer profileId, Authentication authentication) {
        UserProfile profile = userService.verifyProfileOwner(profileId, authentication);
        List<WatchHistory> history = watchHistoryRepository.findByProfileIdOrderByLastWatchedAtDesc(profileId);
        Map<Integer, Video> videos = videosById(history.stream().map(WatchHistory::getVideoId).toList());
        Map<Integer, Episode> episodes = episodesById(history.stream()
                .map(WatchHistory::getEpisodeId)
                .filter(episodeId -> episodeId != null)
                .toList());
        Map<Integer, Season> seasons = seasonsById(episodes.values().stream()
                .map(Episode::getSeasonId)
                .toList());
        return history.stream()
                .filter(item -> isAccessibleHistory(item, profile, videos, episodes, seasons, authentication))
                .toList();
    }

    public VideoLike like(Integer profileId, Integer videoId, Authentication authentication) {
        UserProfile profile = userService.verifyProfileOwner(profileId, authentication);
        verifyAccessiblePublishedVideo(profile, videoId, authentication);
        VideoLike like = likeRepository.findByProfileIdAndVideoId(profileId, videoId).orElseGet(VideoLike::new);
        like.setProfileId(profileId);
        like.setVideoId(videoId);
        like.setLiked(true);
        return likeRepository.save(like);
    }

    public VideoLike unlike(Integer profileId, Integer videoId, Authentication authentication) {
        userService.verifyProfileOwner(profileId, authentication);
        VideoLike like = likeRepository.findByProfileIdAndVideoId(profileId, videoId)
                .orElseThrow(() -> new ApiException("Like not found"));
        like.setLiked(false);
        return likeRepository.save(like);
    }

    public boolean isLiked(Integer profileId, Integer videoId, Authentication authentication) {
        userService.verifyProfileOwner(profileId, authentication);
        return likeRepository.findByProfileIdAndVideoId(profileId, videoId)
                .map(VideoLike::getLiked)
                .orElse(false);
    }

    public Long likeCount(Integer videoId) {
        return likeRepository.countByVideoIdAndLiked(videoId, true);
    }

    public Review review(Integer profileId, ReviewRequest request, Authentication authentication) {
        UserProfile profile = userService.verifyProfileOwner(profileId, authentication);
        verifyAccessiblePublishedVideo(profile, request.getVideoId(), authentication);
        if (request.getRating() == null || request.getRating() < 1 || request.getRating() > 5) {
            throw new ApiException("Rating must be between 1 and 5");
        }
        Review review = reviewRepository.findByProfileIdAndVideoId(profileId, request.getVideoId()).orElseGet(Review::new);
        review.setProfileId(profileId);
        review.setVideoId(request.getVideoId());
        review.setRating(request.getRating());
        review.setComment(request.getComment());
        return reviewRepository.save(review);
    }

    public SearchHistory saveSearch(Integer profileId, String query, Authentication authentication) {
        userService.verifyProfileOwner(profileId, authentication);
        if (query == null || query.isBlank()) {
            throw new ApiException("Search query is required");
        }
        SearchHistory search = new SearchHistory();
        search.setProfileId(profileId);
        search.setSearchText(query.trim());
        return searchHistoryRepository.save(search);
    }

    public List<SearchHistory> searchHistory(Integer profileId, Authentication authentication) {
        userService.verifyProfileOwner(profileId, authentication);
        return searchHistoryRepository.findByProfileIdOrderBySearchedAtDesc(profileId);
    }

    @Transactional
    public StreamingSession startStreaming(Integer profileId, StreamingSessionRequest request,
                                           Authentication authentication, HttpServletRequest httpRequest) {
        UserProfile profile = userService.verifyProfileOwner(profileId, authentication);
        verifyAccessiblePublishedVideo(profile, request.getVideoId(), authentication);
        verifyEpisodeForVideo(request.getEpisodeId(), request.getVideoId());
        List<Integer> profileIds = userService.myProfiles(authentication).stream()
                .map(UserProfile::getProfileId)
                .toList();

        Optional<Subscription> activeSubscription = subscriptionService.activeSubscriptionOptional(authentication);
        Integer subscriptionId = null;
        int maxScreens = 1;
        if (activeSubscription.isPresent()) {
            Subscription locked = subscriptionService.lockSubscription(
                    activeSubscription.get().getSubscriptionId());
            subscriptionId = locked.getSubscriptionId();
            maxScreens = subscriptionService.planFor(locked).getMaxScreens();
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.minusMinutes(2);
        if (subscriptionId == null) {
            sessionRepository.expireStaleFreeSessions(profileIds, SessionStatus.ACTIVE,
                    SessionStatus.EXPIRED, cutoff, now);
        } else {
            sessionRepository.expireStaleForSubscription(subscriptionId, SessionStatus.ACTIVE,
                    SessionStatus.EXPIRED, cutoff, now);
        }

        List<StreamingSession> sameDeviceSessions = sessionRepository
                .findByProfileIdInAndDeviceIdAndSessionStatusOrderByLastActivityAtDesc(
                        profileIds, request.getDeviceId(), SessionStatus.ACTIVE);
        StreamingSession reusable = null;
        for (StreamingSession existing : sameDeviceSessions) {
            if (reusable == null && java.util.Objects.equals(existing.getSubscriptionId(), subscriptionId)) {
                reusable = existing;
            } else {
                endSession(existing, now);
                sessionRepository.save(existing);
            }
        }
        if (reusable != null) {
            applyPlayback(reusable, profileId, request, httpRequest, subscriptionId, now);
            return sessionRepository.save(reusable);
        }

        long activeScreens = subscriptionId == null
                ? sessionRepository.countActiveFreeDevices(profileIds, SessionStatus.ACTIVE, cutoff)
                : sessionRepository.countActiveDevices(subscriptionId, SessionStatus.ACTIVE, cutoff);
        if (activeScreens >= maxScreens) {
            throw new ApiException("Your plan allows playback on up to " + maxScreens
                    + " screen" + (maxScreens == 1 ? "" : "s") + " at the same time.");
        }
        StreamingSession session = new StreamingSession();
        applyPlayback(session, profileId, request, httpRequest, subscriptionId, now);
        return sessionRepository.save(session);
    }

    @Transactional
    public StreamingSession endStreaming(Integer sessionId, Authentication authentication) {
        StreamingSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ApiException("Streaming session not found"));
        userService.verifyProfileOwner(session.getProfileId(), authentication);
        if (session.getSessionStatus() == SessionStatus.ACTIVE) {
            endSession(session, LocalDateTime.now());
        }
        return sessionRepository.save(session);
    }

    @Transactional
    public StreamingSession heartbeat(Integer sessionId, Authentication authentication) {
        StreamingSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ApiException("Streaming session not found"));
        userService.verifyProfileOwner(session.getProfileId(), authentication);
        if (session.getSessionStatus() != SessionStatus.ACTIVE) {
            throw new ApiException("Streaming session is no longer active");
        }
        session.setLastActivityAt(LocalDateTime.now());
        return sessionRepository.save(session);
    }

    @Transactional
    public StreamingSession requireActiveMediaSession(Integer sessionId, Integer profileId, Integer videoId,
                                                       Authentication authentication) {
        StreamingSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new AccessDeniedException("An active streaming session is required"));
        userService.verifyProfileOwner(session.getProfileId(), authentication);
        LocalDateTime now = LocalDateTime.now();
        boolean stale = session.getLastActivityAt() == null
                || session.getLastActivityAt().isBefore(now.minusMinutes(2));
        if (stale && session.getSessionStatus() == SessionStatus.ACTIVE) {
            session.setSessionStatus(SessionStatus.EXPIRED);
            session.setEndedAt(now);
            sessionRepository.save(session);
        }
        if (session.getSessionStatus() != SessionStatus.ACTIVE || stale
                || !session.getProfileId().equals(profileId) || !session.getVideoId().equals(videoId)) {
            throw new AccessDeniedException("An active streaming session is required for this media");
        }
        session.setLastActivityAt(now);
        return sessionRepository.save(session);
    }

    public VideoShare share(Integer profileId, ShareRequest request, Authentication authentication) {
        UserProfile profile = userService.verifyProfileOwner(profileId, authentication);
        verifyAccessiblePublishedVideo(profile, request.getVideoId(), authentication);
        VideoShare share = new VideoShare();
        share.setProfileId(profileId);
        share.setVideoId(request.getVideoId());
        share.setPlatform(request.getPlatform());
        share.setShareUrl("http://localhost:8080/api/content/videos/" + request.getVideoId());
        return shareRepository.save(share);
    }

    public List<StreamingSession> streamingSessions(Integer profileId, Authentication authentication) {
        userService.verifyProfileOwner(profileId, authentication);
        return sessionRepository.findByProfileId(profileId);
    }

    public List<VideoShare> shares(Integer profileId, Authentication authentication) {
        userService.verifyProfileOwner(profileId, authentication);
        return shareRepository.findByProfileId(profileId);
    }

    public List<Notification> notifications(Authentication authentication) {
        Integer userId = userService.currentUser(authentication).getUserId();
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public Notification readNotification(Integer notificationId, Authentication authentication) {
        Integer userId = userService.currentUser(authentication).getUserId();
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ApiException("Notification not found"));
        if (!notification.getUserId().equals(userId)) {
            throw new ApiException("Notification does not belong to logged in user");
        }
        notification.setStatus(NotificationStatus.READ);
        return notificationRepository.save(notification);
    }

    private Video verifyAccessiblePublishedVideo(UserProfile profile, Integer videoId,
                                                 Authentication authentication) {
        Video video = videoRepository.findById(videoId).orElseThrow(() -> new ApiException("Video not found"));
        if (video.getStatus() != ContentStatus.PUBLISHED) {
            throw new ApiException("Video is not available");
        }
        entitlementService.requireVideoAccess(profile, video, authentication);
        return video;
    }

    private void verifyEpisodeForVideo(Integer episodeId, Integer videoId) {
        if (episodeId == null) {
            return;
        }
        Episode episode = episodeRepository.findById(episodeId)
                .orElseThrow(() -> new ApiException("Episode not found"));
        Season season = seasonRepository.findById(episode.getSeasonId())
                .orElseThrow(() -> new ApiException("Season not found"));
        if (episode.getStatus() != ContentStatus.PUBLISHED || !videoId.equals(season.getVideoId())) {
            throw new ApiException("Episode is not available for this video");
        }
    }

    private Map<Integer, Video> videosById(List<Integer> videoIds) {
        return videoRepository.findAllById(videoIds).stream()
                .collect(Collectors.toMap(Video::getVideoId, Function.identity()));
    }

    private Map<Integer, Episode> episodesById(List<Integer> episodeIds) {
        return episodeRepository.findAllById(episodeIds).stream()
                .collect(Collectors.toMap(Episode::getEpisodeId, Function.identity()));
    }

    private Map<Integer, Season> seasonsById(List<Integer> seasonIds) {
        return seasonRepository.findAllById(seasonIds).stream()
                .collect(Collectors.toMap(Season::getSeasonId, Function.identity()));
    }

    private boolean isAccessiblePublishedVideo(UserProfile profile, Video video, Authentication authentication) {
        return video != null && video.getStatus() == ContentStatus.PUBLISHED
                && entitlementService.canAccessVideo(profile, video, authentication);
    }

    private boolean isAccessibleHistory(WatchHistory item, UserProfile profile,
                                        Map<Integer, Video> videos, Map<Integer, Episode> episodes,
                                        Map<Integer, Season> seasons, Authentication authentication) {
        if (!isAccessiblePublishedVideo(profile, videos.get(item.getVideoId()), authentication)) {
            return false;
        }
        if (item.getEpisodeId() == null) {
            return true;
        }
        Episode episode = episodes.get(item.getEpisodeId());
        if (episode == null || episode.getStatus() != ContentStatus.PUBLISHED) {
            return false;
        }
        Season season = seasons.get(episode.getSeasonId());
        return season != null && item.getVideoId().equals(season.getVideoId());
    }

    private void applyPlayback(StreamingSession session, Integer profileId, StreamingSessionRequest request,
                               HttpServletRequest httpRequest, Integer subscriptionId, LocalDateTime now) {
        session.setProfileId(profileId);
        session.setSubscriptionId(subscriptionId);
        session.setVideoId(request.getVideoId());
        session.setEpisodeId(request.getEpisodeId());
        session.setDeviceName(request.getDeviceName());
        session.setDeviceId(request.getDeviceId());
        session.setIpAddress(httpRequest.getRemoteAddr());
        session.setSessionStatus(SessionStatus.ACTIVE);
        session.setEndedAt(null);
        session.setLastActivityAt(now);
    }

    private void endSession(StreamingSession session, LocalDateTime endedAt) {
        session.setSessionStatus(SessionStatus.ENDED);
        session.setEndedAt(endedAt);
        session.setLastActivityAt(endedAt);
    }
}
