package com.videostreaming.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.videostreaming.dto.SubscriptionPlanRequest;
import com.videostreaming.dto.VideoRequest;
import com.videostreaming.entity.SubscriptionPlan;
import com.videostreaming.entity.User;
import com.videostreaming.entity.Video;
import com.videostreaming.entity.VideoAccessLevel;
import com.videostreaming.repository.*;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

@ExtendWith(MockitoExtension.class)
class AdminServiceAccessLevelTest {

    @Mock private CategoryRepository categoryRepository;
    @Mock private VideoRepository videoRepository;
    @Mock private VideoCategoryRepository videoCategoryRepository;
    @Mock private SeasonRepository seasonRepository;
    @Mock private EpisodeRepository episodeRepository;
    @Mock private SubscriptionPlanRepository planRepository;
    @Mock private UserRepository userRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private UserService userService;
    @Mock private Authentication authentication;
    @InjectMocks private AdminService service;

    @Test
    void adminCreatesAndUpdatesVideoAccessLevel() {
        when(videoRepository.save(any(Video.class))).thenAnswer(invocation -> invocation.getArgument(0));
        User admin = new User();
        admin.setUserId(1);
        when(userService.currentUser(authentication)).thenReturn(admin);
        VideoRequest create = videoRequest(VideoAccessLevel.ELITE);
        Video created = service.addVideo(create, authentication);
        assertEquals(VideoAccessLevel.ELITE, created.getAccessLevel());

        created.setVideoId(10);
        when(videoRepository.findById(10)).thenReturn(Optional.of(created));
        Video updated = service.updateVideo(10, videoRequest(VideoAccessLevel.PREMIUM));
        assertEquals(VideoAccessLevel.PREMIUM, updated.getAccessLevel());
    }

    @Test
    void adminCreatesAndUpdatesExplicitPlanPermissions() {
        when(planRepository.save(any(SubscriptionPlan.class))).thenAnswer(invocation -> invocation.getArgument(0));
        SubscriptionPlanRequest create = planRequest(Set.of(VideoAccessLevel.FREE, VideoAccessLevel.ELITE));
        SubscriptionPlan plan = service.addPlan(create);
        assertEquals(create.getAllowedVideoLevels(), plan.getAllowedVideoLevels());

        plan.setPlanId(5);
        when(planRepository.findById(5)).thenReturn(Optional.of(plan));
        SubscriptionPlanRequest update = planRequest(Set.of(VideoAccessLevel.FREE, VideoAccessLevel.PREMIUM));
        SubscriptionPlan updated = service.updatePlan(5, update);
        assertEquals(update.getAllowedVideoLevels(), updated.getAllowedVideoLevels());
    }

    private VideoRequest videoRequest(VideoAccessLevel level) {
        VideoRequest request = new VideoRequest();
        request.setTitle("Test video");
        request.setVideoUrl("/api/user/media/test.mp4");
        request.setAccessLevel(level);
        return request;
    }

    private SubscriptionPlanRequest planRequest(Set<VideoAccessLevel> levels) {
        SubscriptionPlanRequest request = new SubscriptionPlanRequest();
        request.setPlanName("Test plan");
        request.setPrice(BigDecimal.TEN);
        request.setDurationDays(30);
        request.setMaxScreens(2);
        request.setAllowedVideoLevels(levels);
        return request;
    }
}
