package com.videostreaming.repository;

import com.videostreaming.entity.VideoShare;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VideoShareRepository extends JpaRepository<VideoShare, Integer> {
    List<VideoShare> findByProfileId(Integer profileId);
    Long countByVideoId(Integer videoId);
}
