package com.videostreaming.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "profile_id")
    private Integer profileId;

    @Column(name = "user_id", nullable = false)
    private Integer userId;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "avatar_name")
    private String avatarName;

    @Enumerated(EnumType.STRING)
    @Column(name = "age_rating_preference", nullable = false)
    private AgeRating ageRatingPreference = AgeRating.ALL;

    @Column(name = "language_preference")
    private String languagePreference;

    @Column(name = "is_default", nullable = false)
    private Boolean defaultProfile = false;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public Integer getProfileId() { return profileId; }
    public void setProfileId(Integer profileId) { this.profileId = profileId; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getAvatarName() { return avatarName; }
    public void setAvatarName(String avatarName) { this.avatarName = avatarName; }
    public AgeRating getAgeRatingPreference() { return ageRatingPreference; }
    public void setAgeRatingPreference(AgeRating ageRatingPreference) { this.ageRatingPreference = ageRatingPreference; }
    public String getLanguagePreference() { return languagePreference; }
    public void setLanguagePreference(String languagePreference) { this.languagePreference = languagePreference; }
    public Boolean getDefaultProfile() { return defaultProfile; }
    public void setDefaultProfile(Boolean defaultProfile) { this.defaultProfile = defaultProfile; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
