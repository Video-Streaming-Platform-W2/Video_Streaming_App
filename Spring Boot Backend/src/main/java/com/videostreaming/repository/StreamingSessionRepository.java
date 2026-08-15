package com.videostreaming.repository;

import com.videostreaming.entity.StreamingSession;
import com.videostreaming.entity.SessionStatus;
import java.util.List;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StreamingSessionRepository extends JpaRepository<StreamingSession, Integer> {
    List<StreamingSession> findByProfileId(Integer profileId);
    Long countByProfileIdInAndSessionStatus(List<Integer> profileIds, SessionStatus status);

    List<StreamingSession> findBySubscriptionIdAndDeviceIdAndSessionStatusOrderByLastActivityAtDesc(
            Integer subscriptionId, String deviceId, SessionStatus status);

    List<StreamingSession> findByProfileIdInAndDeviceIdAndSessionStatusOrderByLastActivityAtDesc(
            List<Integer> profileIds, String deviceId, SessionStatus status);

    @Query("select count(distinct s.deviceId) from StreamingSession s "
            + "where s.subscriptionId = :subscriptionId and s.sessionStatus = :status "
            + "and s.lastActivityAt >= :cutoff")
    long countActiveDevices(@Param("subscriptionId") Integer subscriptionId,
                            @Param("status") SessionStatus status,
                            @Param("cutoff") LocalDateTime cutoff);

    @Query("select count(distinct s.deviceId) from StreamingSession s "
            + "where s.profileId in :profileIds and s.subscriptionId is null "
            + "and s.sessionStatus = :status and s.lastActivityAt >= :cutoff")
    long countActiveFreeDevices(@Param("profileIds") List<Integer> profileIds,
                                @Param("status") SessionStatus status,
                                @Param("cutoff") LocalDateTime cutoff);

    @Modifying
    @Query("update StreamingSession s set s.sessionStatus = :expired, s.endedAt = :now "
            + "where s.subscriptionId = :subscriptionId and s.sessionStatus = :active "
            + "and s.lastActivityAt < :cutoff")
    int expireStaleForSubscription(@Param("subscriptionId") Integer subscriptionId,
                                   @Param("active") SessionStatus active,
                                   @Param("expired") SessionStatus expired,
                                   @Param("cutoff") LocalDateTime cutoff,
                                   @Param("now") LocalDateTime now);

    @Modifying
    @Query("update StreamingSession s set s.sessionStatus = :expired, s.endedAt = :now "
            + "where s.profileId in :profileIds and s.subscriptionId is null "
            + "and s.sessionStatus = :active and s.lastActivityAt < :cutoff")
    int expireStaleFreeSessions(@Param("profileIds") List<Integer> profileIds,
                                @Param("active") SessionStatus active,
                                @Param("expired") SessionStatus expired,
                                @Param("cutoff") LocalDateTime cutoff,
                                @Param("now") LocalDateTime now);
}
