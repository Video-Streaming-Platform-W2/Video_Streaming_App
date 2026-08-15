package com.videostreaming.repository;

import com.videostreaming.entity.VideoCategory;
import java.util.List;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VideoCategoryRepository extends JpaRepository<VideoCategory, Integer> {
    List<VideoCategory> findByVideoId(Integer videoId);
    List<VideoCategory> findByCategoryId(Integer categoryId);
    List<VideoCategory> findByVideoIdIn(Collection<Integer> videoIds);
    void deleteByVideoId(Integer videoId);
}
