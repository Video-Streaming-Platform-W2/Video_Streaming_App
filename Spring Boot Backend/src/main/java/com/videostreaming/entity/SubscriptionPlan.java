package com.videostreaming.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "subscription_plans")
public class SubscriptionPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "plan_id")
    private Integer planId;

    @Column(name = "plan_name", nullable = false, unique = true)
    private String planName;

    private String description;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(name = "duration_days", nullable = false)
    private Integer durationDays;

    @Column(name = "max_screens", nullable = false)
    private Integer maxScreens = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "video_quality", nullable = false)
    private VideoQuality videoQuality = VideoQuality.HD;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "subscription_plan_video_levels",
            joinColumns = @JoinColumn(name = "plan_id"))
    @Column(name = "access_level", nullable = false)
    @Enumerated(EnumType.STRING)
    private Set<VideoAccessLevel> allowedVideoLevels = new LinkedHashSet<>(Set.of(VideoAccessLevel.FREE));

    @Enumerated(EnumType.STRING)
    private CommonStatus status = CommonStatus.ACTIVE;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public Integer getPlanId() { return planId; }
    public void setPlanId(Integer planId) { this.planId = planId; }
    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getDurationDays() { return durationDays; }
    public void setDurationDays(Integer durationDays) { this.durationDays = durationDays; }
    public Integer getMaxScreens() { return maxScreens; }
    public void setMaxScreens(Integer maxScreens) { this.maxScreens = maxScreens; }
    public VideoQuality getVideoQuality() { return videoQuality; }
    public void setVideoQuality(VideoQuality videoQuality) { this.videoQuality = videoQuality; }
    public Set<VideoAccessLevel> getAllowedVideoLevels() { return allowedVideoLevels; }
    public void setAllowedVideoLevels(Set<VideoAccessLevel> allowedVideoLevels) {
        this.allowedVideoLevels = allowedVideoLevels == null
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(allowedVideoLevels);
    }
    public CommonStatus getStatus() { return status; }
    public void setStatus(CommonStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
