package com.videostreaming.repository;

import com.videostreaming.entity.WatchHistory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchHistoryRepository extends JpaRepository<WatchHistory, Integer> {
    List<WatchHistory> findByProfileIdOrderByLastWatchedAtDesc(Integer profileId);
    Optional<WatchHistory> findByProfileIdAndVideoIdAndEpisodeId(Integer profileId, Integer videoId, Integer episodeId);
}
