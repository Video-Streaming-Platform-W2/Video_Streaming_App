package com.videostreaming.service;

import com.videostreaming.dto.AuthResponse;
import com.videostreaming.dto.LoginRequest;
import com.videostreaming.dto.RegisterRequest;
import com.videostreaming.entity.Role;
import com.videostreaming.entity.User;
import com.videostreaming.entity.UserProfile;
import com.videostreaming.entity.VerifiedStatus;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.UserProfileRepository;
import com.videostreaming.repository.UserRepository;
import com.videostreaming.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, UserProfileRepository profileRepository,
                       PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ApiException("Email already registered");
        }
        if (userRepository.existsByMobile(request.getMobile())) {
            throw new ApiException("Mobile already registered");
        }

        User user = new User();
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setMobile(request.getMobile());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.USER);
        user.setVerifiedStatus(VerifiedStatus.VERIFIED);
        User savedUser = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUserId(savedUser.getUserId());
        profile.setDisplayName(savedUser.getFullName());
        profile.setDefaultProfile(true);
        profileRepository.save(profile);

        return buildAuthResponse(savedUser);
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ApiException("Invalid login details"));
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        return new AuthResponse(user.getUserId(), user.getFullName(), user.getEmail(),
                user.getRole(), jwtService.generateToken(user));
    }
}
