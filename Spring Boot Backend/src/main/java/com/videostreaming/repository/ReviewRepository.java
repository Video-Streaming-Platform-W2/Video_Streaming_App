package com.videostreaming.repository;

import com.videostreaming.entity.Review;
import com.videostreaming.entity.ReviewStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, Integer> {
    List<Review> findByVideoId(Integer videoId);
    List<Review> findByVideoIdAndStatus(Integer videoId, ReviewStatus status);
    List<Review> findByProfileIdAndStatus(Integer profileId, ReviewStatus status);
    List<Review> findByStatus(ReviewStatus status);
    Optional<Review> findByProfileIdAndVideoId(Integer profileId, Integer videoId);
}
