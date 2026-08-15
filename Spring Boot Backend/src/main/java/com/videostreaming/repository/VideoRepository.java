package com.videostreaming.repository;

import com.videostreaming.entity.ContentStatus;
import com.videostreaming.entity.ContentType;
import com.videostreaming.entity.Video;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VideoRepository extends JpaRepository<Video, Integer> {
    List<Video> findByStatus(ContentStatus status);
    List<Video> findByTitleContainingIgnoreCaseAndStatus(String title, ContentStatus status);
    List<Video> findByContentTypeAndStatus(ContentType contentType, ContentStatus status);
    boolean existsByVideoUrlAndStatus(String videoUrl, ContentStatus status);
    Optional<Video> findByVideoUrlAndStatus(String videoUrl, ContentStatus status);
}
