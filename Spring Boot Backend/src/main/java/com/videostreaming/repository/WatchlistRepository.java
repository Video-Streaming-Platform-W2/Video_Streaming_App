package com.videostreaming.repository;

import com.videostreaming.entity.Watchlist;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchlistRepository extends JpaRepository<Watchlist, Integer> {
    List<Watchlist> findByProfileId(Integer profileId);
    Optional<Watchlist> findByProfileIdAndVideoId(Integer profileId, Integer videoId);
    void deleteByProfileIdAndVideoId(Integer profileId, Integer videoId);
}
