package com.videostreaming.dto;

import com.videostreaming.entity.AgeRating;
import jakarta.validation.constraints.NotBlank;

public class ProfileRequest {
    @NotBlank
    private String displayName;
    private String avatarName;
    private AgeRating ageRatingPreference = AgeRating.ALL;
    private String languagePreference;
    private Boolean defaultProfile = false;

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
}
