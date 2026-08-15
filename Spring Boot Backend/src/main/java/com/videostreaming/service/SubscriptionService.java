package com.videostreaming.service;

import com.videostreaming.entity.*;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.PaymentRepository;
import com.videostreaming.repository.SubscriptionPlanRepository;
import com.videostreaming.repository.SubscriptionRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubscriptionService {

    private final SubscriptionPlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRepository paymentRepository;
    private final UserService userService;

    public SubscriptionService(SubscriptionPlanRepository planRepository, SubscriptionRepository subscriptionRepository,
                               PaymentRepository paymentRepository, UserService userService) {
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentRepository = paymentRepository;
        this.userService = userService;
    }

    public List<SubscriptionPlan> activePlans() {
        return planRepository.findByStatus(CommonStatus.ACTIVE);
    }

    public List<Subscription> mySubscriptions(Authentication authentication) {
        return subscriptionRepository.findByUserId(userService.currentUser(authentication).getUserId());
    }

    public List<Payment> myPayments(Authentication authentication) {
        return paymentRepository.findByUserId(userService.currentUser(authentication).getUserId());
    }

    public Subscription cancel(Authentication authentication, Integer subscriptionId) {
        Integer userId = userService.currentUser(authentication).getUserId();
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ApiException("Subscription not found"));
        if (!subscription.getUserId().equals(userId)) {
            throw new ApiException("Subscription does not belong to logged in user");
        }
        subscription.setSubscriptionStatus(SubscriptionStatus.CANCELLED);
        subscription.setAutoRenew(false);
        return subscriptionRepository.save(subscription);
    }

    public void requireActiveSubscription(Authentication authentication) {
        activeSubscription(authentication);
    }

    public SubscriptionPlan activePlan(Authentication authentication) {
        Subscription subscription = activeSubscription(authentication);
        return planRepository.findById(subscription.getPlanId())
                .orElseThrow(() -> new ApiException("Subscription plan not found"));
    }

    @Transactional
    public Optional<Subscription> activeSubscriptionOptional(Authentication authentication) {
        Integer userId = userService.currentUser(authentication).getUserId();
        Optional<Subscription> found = subscriptionRepository
                .findFirstByUserIdAndSubscriptionStatusOrderByEndDateDesc(userId, SubscriptionStatus.ACTIVE);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Subscription subscription = found.get();
        if (subscription.getEndDate().isBefore(LocalDate.now())) {
            subscription.setSubscriptionStatus(SubscriptionStatus.EXPIRED);
            subscriptionRepository.save(subscription);
            return Optional.empty();
        }
        return Optional.of(subscription);
    }

    public Optional<SubscriptionPlan> activePlanOptional(Authentication authentication) {
        return activeSubscriptionOptional(authentication).map(subscription -> planRepository
                .findById(subscription.getPlanId())
                .orElseThrow(() -> new ApiException("Subscription plan not found")));
    }

    public Subscription lockSubscription(Integer subscriptionId) {
        return subscriptionRepository.findByIdForUpdate(subscriptionId)
                .orElseThrow(() -> new ApiException("Subscription not found"));
    }

    public SubscriptionPlan planFor(Subscription subscription) {
        return planRepository.findById(subscription.getPlanId())
                .orElseThrow(() -> new ApiException("Subscription plan not found"));
    }

    public Subscription activeSubscription(Authentication authentication) {
        Subscription subscription = activeSubscriptionOptional(authentication)
                .orElseThrow(() -> new ApiException("Active subscription required to stream videos"));
        return subscription;
    }
}
