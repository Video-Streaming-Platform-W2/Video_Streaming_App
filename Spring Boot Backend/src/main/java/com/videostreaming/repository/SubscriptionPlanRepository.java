package com.videostreaming.repository;

import com.videostreaming.entity.CommonStatus;
import com.videostreaming.entity.SubscriptionPlan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Integer> {
    List<SubscriptionPlan> findByStatus(CommonStatus status);
}
