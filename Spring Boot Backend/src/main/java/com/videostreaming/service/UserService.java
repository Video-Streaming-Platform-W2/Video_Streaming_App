package com.videostreaming.service;

import com.videostreaming.dto.ProfileRequest;
import com.videostreaming.entity.User;
import com.videostreaming.entity.UserProfile;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.UserProfileRepository;
import com.videostreaming.repository.UserRepository;
import java.util.List;
import java.nio.file.Path;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final FileStorageService fileStorageService;

    public UserService(UserRepository userRepository, UserProfileRepository profileRepository,
                       FileStorageService fileStorageService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.fileStorageService = fileStorageService;
    }

    public User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ApiException("Logged in user not found"));
    }

    @Transactional
    public UserProfile createProfile(Authentication authentication, ProfileRequest request) {
        User user = currentUser(authentication);
        List<UserProfile> existingProfiles = profileRepository.findByUserId(user.getUserId());
        if (existingProfiles.size() >= 5) {
            throw new ApiException("A maximum of 5 profiles is allowed");
        }
        boolean makeDefault = existingProfiles.isEmpty() || Boolean.TRUE.equals(request.getDefaultProfile());
        if (makeDefault) {
            unsetOtherDefaults(existingProfiles, null);
        }
        UserProfile profile = new UserProfile();
        profile.setUserId(user.getUserId());
        profile.setDisplayName(request.getDisplayName());
        profile.setAvatarName(request.getAvatarName());
        profile.setAgeRatingPreference(request.getAgeRatingPreference());
        profile.setLanguagePreference(request.getLanguagePreference());
        profile.setDefaultProfile(makeDefault);
        return profileRepository.save(profile);
    }

    public List<UserProfile> myProfiles(Authentication authentication) {
        return profileRepository.findByUserId(currentUser(authentication).getUserId());
    }

    @Transactional
    public UserProfile updateProfile(Integer profileId, Authentication authentication, ProfileRequest request) {
        UserProfile profile = verifyProfileOwner(profileId, authentication);
        if (Boolean.TRUE.equals(request.getDefaultProfile())) {
            unsetOtherDefaults(profileRepository.findByUserId(profile.getUserId()), profileId);
        }
        profile.setDisplayName(request.getDisplayName());
        profile.setAvatarName(request.getAvatarName());
        profile.setAgeRatingPreference(request.getAgeRatingPreference());
        profile.setLanguagePreference(request.getLanguagePreference());
        profile.setDefaultProfile(Boolean.TRUE.equals(request.getDefaultProfile()));
        return profileRepository.save(profile);
    }

    public void deleteProfile(Integer profileId, Authentication authentication) {
        UserProfile profile = verifyProfileOwner(profileId, authentication);
        List<UserProfile> profiles = profileRepository.findByUserId(profile.getUserId());
        if (profiles.size() == 1) {
            throw new ApiException("The last profile cannot be deleted");
        }
        profileRepository.delete(profile);
        fileStorageService.deleteProfilePhoto(profile.getAvatarName());
    }

    public UserProfile uploadProfilePhoto(Integer profileId, Authentication authentication, MultipartFile file) {
        UserProfile profile = verifyProfileOwner(profileId, authentication);
        String oldPhoto = profile.getAvatarName();
        String newPhoto = fileStorageService.storeProfilePhoto(profileId, file);
        profile.setAvatarName(newPhoto);
        UserProfile savedProfile = profileRepository.save(profile);
        if (!newPhoto.equals(oldPhoto)) fileStorageService.deleteProfilePhoto(oldPhoto);
        return savedProfile;
    }

    public Path profilePhoto(Integer profileId, Authentication authentication) {
        UserProfile profile = verifyProfileOwner(profileId, authentication);
        if (profile.getAvatarName() == null || profile.getAvatarName().isBlank()) {
            throw new ApiException("Profile photo not found");
        }
        return fileStorageService.resolveProfilePhoto(profile.getAvatarName());
    }

    public UserProfile verifyProfileOwner(Integer profileId, Authentication authentication) {
        User user = currentUser(authentication);
        return profileRepository.findByProfileIdAndUserId(profileId, user.getUserId())
                .orElseThrow(() -> new AccessDeniedException("Profile does not belong to the logged in user"));
    }

    private void unsetOtherDefaults(List<UserProfile> profiles, Integer selectedProfileId) {
        List<UserProfile> otherDefaults = profiles.stream()
                .filter(profile -> Boolean.TRUE.equals(profile.getDefaultProfile()))
                .filter(profile -> selectedProfileId == null || !selectedProfileId.equals(profile.getProfileId()))
                .peek(profile -> profile.setDefaultProfile(false))
                .toList();
        if (!otherDefaults.isEmpty()) {
            profileRepository.saveAll(otherDefaults);
        }
    }
}
