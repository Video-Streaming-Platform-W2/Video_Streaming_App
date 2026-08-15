package com.videostreaming.dto;

import com.videostreaming.entity.VideoQuality;
import com.videostreaming.entity.VideoAccessLevel;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotEmpty;
import java.math.BigDecimal;
import java.util.Set;

public class SubscriptionPlanRequest {
    @NotBlank
    private String planName;
    private String description;
    @NotNull
    @DecimalMin("0.0")
    private BigDecimal price;
    @NotNull
    @Positive
    private Integer durationDays;
    @Positive
    private Integer maxScreens;
    private VideoQuality videoQuality;
    @NotNull
    @NotEmpty
    private Set<VideoAccessLevel> allowedVideoLevels;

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
    public void setAllowedVideoLevels(Set<VideoAccessLevel> allowedVideoLevels) { this.allowedVideoLevels = allowedVideoLevels; }
}
