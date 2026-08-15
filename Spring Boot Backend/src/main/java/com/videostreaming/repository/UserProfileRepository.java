package com.videostreaming.repository;

import com.videostreaming.entity.UserProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserProfileRepository extends JpaRepository<UserProfile, Integer> {
    List<UserProfile> findByUserId(Integer userId);
    Optional<UserProfile> findByProfileIdAndUserId(Integer profileId, Integer userId);
}
