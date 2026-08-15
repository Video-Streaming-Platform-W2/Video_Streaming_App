package com.videostreaming.service;

import com.videostreaming.dto.PaymentVerificationResponse;
import com.videostreaming.entity.Notification;
import com.videostreaming.entity.NotificationType;
import com.videostreaming.entity.Payment;
import com.videostreaming.entity.PaymentStatus;
import com.videostreaming.entity.Subscription;
import com.videostreaming.entity.SubscriptionPlan;
import com.videostreaming.entity.SubscriptionStatus;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.NotificationRepository;
import com.videostreaming.repository.PaymentRepository;
import com.videostreaming.repository.SubscriptionPlanRepository;
import com.videostreaming.repository.SubscriptionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentFulfillmentService {
    private final PaymentRepository paymentRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository planRepository;
    private final NotificationRepository notificationRepository;

    public PaymentFulfillmentService(PaymentRepository paymentRepository,
                                     SubscriptionRepository subscriptionRepository,
                                     SubscriptionPlanRepository planRepository,
                                     NotificationRepository notificationRepository) {
        this.paymentRepository = paymentRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.planRepository = planRepository;
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public PaymentVerificationResponse fulfillForUser(Integer localPaymentId, Integer userId,
                                                      String paymentId, String signature) {
        Payment payment = paymentRepository.findByIdForUpdate(localPaymentId)
                .orElseThrow(() -> new ApiException("Payment order not found"));
        if (!payment.getUserId().equals(userId)) {
            throw new AccessDeniedException("Payment order does not belong to logged in user");
        }
        return fulfill(payment, paymentId, signature, false);
    }

    @Transactional
    public PaymentVerificationResponse fulfillFromWebhook(String orderId, String paymentId) {
        Payment payment = paymentRepository.findByRazorpayOrderIdForUpdate(orderId)
                .orElseThrow(() -> new ApiException("Payment order not found"));
        return fulfill(payment, paymentId, null, true);
    }

    private PaymentVerificationResponse fulfill(Payment payment, String paymentId, String signature,
                                                boolean fromWebhook) {
        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {
            if (fromWebhook && !payment.isWebhookProcessed()) {
                payment.setWebhookProcessed(true);
                paymentRepository.save(payment);
            }
            Subscription existing = subscriptionRepository.findById(payment.getSubscriptionId())
                    .orElseThrow(() -> new ApiException("Activated subscription not found"));
            return new PaymentVerificationResponse(payment, existing);
        }
        if (payment.getPaymentStatus() == PaymentStatus.REFUNDED) {
            throw new ApiException("Refunded payment cannot activate a subscription");
        }

        SubscriptionPlan plan = planRepository.findById(payment.getPlanId())
                .orElseThrow(() -> new ApiException("Subscription plan not found"));
        LocalDate startDate = LocalDate.now();
        Subscription subscription = new Subscription();
        subscription.setUserId(payment.getUserId());
        subscription.setPlanId(plan.getPlanId());
        subscription.setStartDate(startDate);
        subscription.setEndDate(startDate.plusDays(plan.getDurationDays()));
        subscription.setSubscriptionStatus(SubscriptionStatus.ACTIVE);
        subscription.setAutoRenew(payment.isAutoRenew());
        Subscription savedSubscription = subscriptionRepository.save(subscription);

        payment.setSubscriptionId(savedSubscription.getSubscriptionId());
        payment.setRazorpayPaymentId(paymentId);
        payment.setRazorpaySignature(signature);
        payment.setTransactionId(paymentId);
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setFailureCode(null);
        payment.setFailureDescription(null);
        payment.setVerifiedAt(LocalDateTime.now());
        payment.setWebhookProcessed(fromWebhook);
        Payment savedPayment = paymentRepository.save(payment);

        Notification notification = new Notification();
        notification.setUserId(payment.getUserId());
        notification.setNotificationType(NotificationType.SUBSCRIPTION);
        notification.setMessage(plan.getPlanName() + " subscription activated until " + subscription.getEndDate());
        notificationRepository.save(notification);
        return new PaymentVerificationResponse(savedPayment, savedSubscription);
    }

    @Transactional
    public void markFailedById(Integer paymentId, Integer userId, String code, String description) {
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ApiException("Payment order not found"));
        if (userId != null && !payment.getUserId().equals(userId)) {
            throw new AccessDeniedException("Payment order does not belong to logged in user");
        }
        markFailed(payment, code, description, false);
    }

    @Transactional
    public void markFailedByOrderId(String orderId, String paymentId, String code, String description) {
        Payment payment = paymentRepository.findByRazorpayOrderIdForUpdate(orderId)
                .orElseThrow(() -> new ApiException("Payment order not found"));
        if (paymentId != null && !paymentId.isBlank()) {
            payment.setRazorpayPaymentId(paymentId);
        }
        markFailed(payment, code, description, true);
    }

    private void markFailed(Payment payment, String code, String description, boolean webhookProcessed) {
        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS || payment.getPaymentStatus() == PaymentStatus.REFUNDED) {
            return;
        }
        payment.setPaymentStatus(PaymentStatus.FAILED);
        payment.setFailureCode(code);
        payment.setFailureDescription(description);
        payment.setWebhookProcessed(webhookProcessed);
        paymentRepository.save(payment);
    }
}
