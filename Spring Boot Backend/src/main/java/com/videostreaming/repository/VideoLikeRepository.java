package com.videostreaming.repository;

import com.videostreaming.entity.VideoLike;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VideoLikeRepository extends JpaRepository<VideoLike, Integer> {
    Optional<VideoLike> findByProfileIdAndVideoId(Integer profileId, Integer videoId);
    List<VideoLike> findByProfileId(Integer profileId);
    List<VideoLike> findByLiked(Boolean liked);
    Long countByVideoIdAndLiked(Integer videoId, Boolean liked);
}
