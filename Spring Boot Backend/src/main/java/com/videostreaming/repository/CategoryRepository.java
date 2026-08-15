package com.videostreaming.repository;

import com.videostreaming.entity.Category;
import com.videostreaming.entity.CommonStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Integer> {
    Optional<Category> findByCategoryName(String categoryName);
    List<Category> findByStatus(CommonStatus status);
}
