package com.videostreaming.repository;

import com.videostreaming.entity.Season;
import com.videostreaming.entity.CommonStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeasonRepository extends JpaRepository<Season, Integer> {
    List<Season> findByVideoId(Integer videoId);
    List<Season> findByVideoIdAndStatus(Integer videoId, CommonStatus status);
}
