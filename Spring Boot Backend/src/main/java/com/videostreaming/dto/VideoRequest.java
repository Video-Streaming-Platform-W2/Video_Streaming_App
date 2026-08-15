package com.videostreaming.dto;

import com.videostreaming.entity.AgeRating;
import com.videostreaming.entity.ContentStatus;
import com.videostreaming.entity.ContentType;
import com.videostreaming.entity.VideoAccessLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class VideoRequest {
    @NotBlank
    private String title;
    private String description;
    @NotNull
    private ContentType contentType;
    private Integer releaseYear;
    private Integer durationMinutes;
    private String language;
    private AgeRating ageRating = AgeRating.ALL;
    @NotNull
    private VideoAccessLevel accessLevel = VideoAccessLevel.FREE;
    private String thumbnailName;
    private String bannerName;
    @NotBlank
    private String videoUrl;
    private String trailerUrl;
    private ContentStatus status = ContentStatus.PUBLISHED;
    private List<Integer> categoryIds;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public ContentType getContentType() { return contentType; }
    public void setContentType(ContentType contentType) { this.contentType = contentType; }
    public Integer getReleaseYear() { return releaseYear; }
    public void setReleaseYear(Integer releaseYear) { this.releaseYear = releaseYear; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public AgeRating getAgeRating() { return ageRating; }
    public void setAgeRating(AgeRating ageRating) { this.ageRating = ageRating; }
    public VideoAccessLevel getAccessLevel() { return accessLevel; }
    public void setAccessLevel(VideoAccessLevel accessLevel) { this.accessLevel = accessLevel; }
    public String getThumbnailName() { return thumbnailName; }
    public void setThumbnailName(String thumbnailName) { this.thumbnailName = thumbnailName; }
    public String getBannerName() { return bannerName; }
    public void setBannerName(String bannerName) { this.bannerName = bannerName; }
    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }
    public String getTrailerUrl() { return trailerUrl; }
    public void setTrailerUrl(String trailerUrl) { this.trailerUrl = trailerUrl; }
    public ContentStatus getStatus() { return status; }
    public void setStatus(ContentStatus status) { this.status = status; }
    public List<Integer> getCategoryIds() { return categoryIds; }
    public void setCategoryIds(List<Integer> categoryIds) { this.categoryIds = categoryIds; }
}
