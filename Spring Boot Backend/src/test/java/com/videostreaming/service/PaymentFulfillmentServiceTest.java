package com.videostreaming.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.videostreaming.dto.PaymentVerificationResponse;
import com.videostreaming.entity.Payment;
import com.videostreaming.entity.PaymentStatus;
import com.videostreaming.entity.Subscription;
import com.videostreaming.entity.SubscriptionPlan;
import com.videostreaming.entity.SubscriptionStatus;
import com.videostreaming.repository.NotificationRepository;
import com.videostreaming.repository.PaymentRepository;
import com.videostreaming.repository.SubscriptionPlanRepository;
import com.videostreaming.repository.SubscriptionRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentFulfillmentServiceTest {
    @Mock private PaymentRepository paymentRepository;
    @Mock private SubscriptionRepository subscriptionRepository;
    @Mock private SubscriptionPlanRepository planRepository;
    @Mock private NotificationRepository notificationRepository;
    @InjectMocks private PaymentFulfillmentService service;

    @Test
    void duplicateVerificationReturnsExistingSubscriptionWithoutCreatingAnother() {
        Payment payment = new Payment();
        payment.setPaymentId(41);
        payment.setUserId(7);
        payment.setSubscriptionId(19);
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        Subscription existing = new Subscription();
        existing.setSubscriptionId(19);
        when(paymentRepository.findByIdForUpdate(41)).thenReturn(Optional.of(payment));
        when(subscriptionRepository.findById(19)).thenReturn(Optional.of(existing));

        PaymentVerificationResponse response = service.fulfillForUser(41, 7, "pay_test", "signature");

        assertSame(existing, response.subscription());
        verify(subscriptionRepository, never()).save(any(Subscription.class));
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void successfulFulfillmentLinksPaymentAndSubscriptionTogether() {
        Payment payment = new Payment();
        payment.setPaymentId(41);
        payment.setUserId(7);
        payment.setPlanId(3);
        payment.setAutoRenew(true);
        payment.setPaymentStatus(PaymentStatus.PENDING);
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setPlanId(3);
        plan.setPlanName("Premium");
        plan.setDurationDays(30);
        when(paymentRepository.findByIdForUpdate(41)).thenReturn(Optional.of(payment));
        when(planRepository.findById(3)).thenReturn(Optional.of(plan));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(invocation -> {
            Subscription subscription = invocation.getArgument(0);
            subscription.setSubscriptionId(19);
            return subscription;
        });
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentVerificationResponse response = service.fulfillForUser(41, 7, "pay_test", "signature");

        assertEquals(PaymentStatus.SUCCESS, response.payment().getPaymentStatus());
        assertEquals(19, response.payment().getSubscriptionId());
        assertEquals(SubscriptionStatus.ACTIVE, response.subscription().getSubscriptionStatus());
        assertEquals(true, response.subscription().getAutoRenew());
        verify(notificationRepository).save(any());
    }
}
