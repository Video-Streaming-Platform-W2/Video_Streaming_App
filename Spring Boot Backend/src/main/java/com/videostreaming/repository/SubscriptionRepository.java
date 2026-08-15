package com.videostreaming.repository;

import com.videostreaming.entity.Subscription;
import com.videostreaming.entity.SubscriptionStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface SubscriptionRepository extends JpaRepository<Subscription, Integer> {
    List<Subscription> findByUserId(Integer userId);
    Optional<Subscription> findFirstByUserIdAndSubscriptionStatusOrderByEndDateDesc(Integer userId, SubscriptionStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Subscription s where s.subscriptionId = :subscriptionId")
    Optional<Subscription> findByIdForUpdate(@Param("subscriptionId") Integer subscriptionId);
}
