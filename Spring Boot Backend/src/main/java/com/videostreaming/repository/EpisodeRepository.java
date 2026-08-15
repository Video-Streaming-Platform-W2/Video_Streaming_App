package com.videostreaming.repository;

import com.videostreaming.entity.Episode;
import com.videostreaming.entity.ContentStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EpisodeRepository extends JpaRepository<Episode, Integer> {
    List<Episode> findBySeasonId(Integer seasonId);
    List<Episode> findBySeasonIdAndStatus(Integer seasonId, ContentStatus status);
    boolean existsByVideoUrlAndStatus(String videoUrl, ContentStatus status);
    Optional<Episode> findByVideoUrlAndStatus(String videoUrl, ContentStatus status);
}
