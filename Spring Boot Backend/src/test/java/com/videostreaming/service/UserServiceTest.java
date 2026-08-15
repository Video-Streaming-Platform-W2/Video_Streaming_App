package com.videostreaming.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;

import com.videostreaming.dto.ProfileRequest;
import com.videostreaming.entity.User;
import com.videostreaming.entity.UserProfile;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.UserProfileRepository;
import com.videostreaming.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserProfileRepository profileRepository;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private UserService userService;

    @Test
    void rejectsMoreThanFiveProfiles() {
        User user = user(10, "user@gmail.com");
        when(authentication.getName()).thenReturn(user.getEmail());
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(user.getUserId()))
                .thenReturn(List.of(new UserProfile(), new UserProfile(), new UserProfile(),
                        new UserProfile(), new UserProfile()));

        ProfileRequest request = new ProfileRequest();
        request.setDisplayName("Extra Profile");

        ApiException exception = assertThrows(ApiException.class,
                () -> userService.createProfile(authentication, request));

        assertEquals("A maximum of 5 profiles is allowed", exception.getMessage());
    }

    @Test
    void returnsOnlyAProfileOwnedByTheLoggedInUser() {
        User user = user(10, "user@gmail.com");
        UserProfile profile = new UserProfile();
        profile.setProfileId(22);
        profile.setUserId(user.getUserId());

        when(authentication.getName()).thenReturn(user.getEmail());
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(profileRepository.findByProfileIdAndUserId(profile.getProfileId(), user.getUserId()))
                .thenReturn(Optional.of(profile));

        UserProfile result = userService.verifyProfileOwner(profile.getProfileId(), authentication);

        assertEquals(profile.getProfileId(), result.getProfileId());
    }

    @Test
    void uploadsPhotoForOwnedProfile() {
        User user = user(10, "user@gmail.com");
        UserProfile profile = new UserProfile();
        profile.setProfileId(22);
        profile.setUserId(user.getUserId());
        profile.setAvatarName("old-photo.png");
        MockMultipartFile file = new MockMultipartFile(
                "file", "new-photo.png", "image/png", "photo".getBytes());

        when(authentication.getName()).thenReturn(user.getEmail());
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(profileRepository.findByProfileIdAndUserId(profile.getProfileId(), user.getUserId()))
                .thenReturn(Optional.of(profile));
        when(fileStorageService.storeProfilePhoto(profile.getProfileId(), file)).thenReturn("new-photo.png");
        when(profileRepository.save(profile)).thenReturn(profile);

        UserProfile result = userService.uploadProfilePhoto(profile.getProfileId(), authentication, file);

        assertEquals("new-photo.png", result.getAvatarName());
        verify(fileStorageService).deleteProfilePhoto("old-photo.png");
    }

    @Test
    void creatingANewDefaultProfileUnsetsTheExistingDefault() {
        User user = user(10, "user@gmail.com");
        UserProfile existingDefault = profile(21, user.getUserId(), true);
        ProfileRequest request = new ProfileRequest();
        request.setDisplayName("New Default");
        request.setDefaultProfile(true);

        when(authentication.getName()).thenReturn(user.getEmail());
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(user.getUserId())).thenReturn(List.of(existingDefault));
        when(profileRepository.save(any(UserProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserProfile result = userService.createProfile(authentication, request);

        assertEquals(false, existingDefault.getDefaultProfile());
        assertEquals(true, result.getDefaultProfile());
        verify(profileRepository).saveAll(List.of(existingDefault));
    }

    @Test
    void updatingAProfileAsDefaultUnsetsOtherDefaults() {
        User user = user(10, "user@gmail.com");
        UserProfile selected = profile(22, user.getUserId(), false);
        UserProfile existingDefault = profile(21, user.getUserId(), true);
        ProfileRequest request = new ProfileRequest();
        request.setDisplayName("Selected");
        request.setDefaultProfile(true);

        when(authentication.getName()).thenReturn(user.getEmail());
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(profileRepository.findByProfileIdAndUserId(selected.getProfileId(), user.getUserId()))
                .thenReturn(Optional.of(selected));
        when(profileRepository.findByUserId(user.getUserId())).thenReturn(List.of(existingDefault, selected));
        when(profileRepository.save(selected)).thenReturn(selected);

        UserProfile result = userService.updateProfile(selected.getProfileId(), authentication, request);

        assertEquals(false, existingDefault.getDefaultProfile());
        assertEquals(true, result.getDefaultProfile());
        verify(profileRepository).saveAll(List.of(existingDefault));
    }

    private User user(Integer userId, String email) {
        User user = new User();
        user.setUserId(userId);
        user.setEmail(email);
        return user;
    }

    private UserProfile profile(Integer profileId, Integer userId, boolean defaultProfile) {
        UserProfile profile = new UserProfile();
        profile.setProfileId(profileId);
        profile.setUserId(userId);
        profile.setDefaultProfile(defaultProfile);
        return profile;
    }
}
