package com.videostreaming.repository;

import com.videostreaming.entity.SearchHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SearchHistoryRepository extends JpaRepository<SearchHistory, Integer> {
    List<SearchHistory> findByProfileIdOrderBySearchedAtDesc(Integer profileId);
}
