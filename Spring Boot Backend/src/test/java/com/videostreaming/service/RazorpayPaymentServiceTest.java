package com.videostreaming.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.videostreaming.config.RazorpayProperties;
import com.videostreaming.dto.CreateRazorpayOrderRequest;
import com.videostreaming.dto.PaymentVerificationResponse;
import com.videostreaming.dto.RazorpayOrderResponse;
import com.videostreaming.dto.VerifyRazorpayPaymentRequest;
import com.videostreaming.entity.CommonStatus;
import com.videostreaming.entity.Payment;
import com.videostreaming.entity.Subscription;
import com.videostreaming.entity.SubscriptionPlan;
import com.videostreaming.entity.User;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.PaymentRepository;
import com.videostreaming.repository.SubscriptionPlanRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class RazorpayPaymentServiceTest {
    @Mock private RazorpayGateway gateway;
    @Mock private PaymentRepository paymentRepository;
    @Mock private SubscriptionPlanRepository planRepository;
    @Mock private PaymentFulfillmentService fulfillmentService;
    @Mock private UserService userService;
    @Mock private Authentication authentication;

    private RazorpayPaymentService service;
    private User user;
    private SubscriptionPlan plan;

    @BeforeEach
    void setUp() {
        RazorpayProperties properties = new RazorpayProperties();
        properties.setKeyId("rzp_test_key");
        properties.setKeySecret("test_secret");
        properties.setWebhookSecret("webhook_secret");
        properties.setCurrency("INR");
        service = new RazorpayPaymentService(properties, gateway, paymentRepository, planRepository,
                fulfillmentService, userService);

        user = new User();
        user.setUserId(7);
        user.setFullName("Test User");
        user.setEmail("test@example.com");
        user.setMobile("9999999999");
        plan = new SubscriptionPlan();
        plan.setPlanId(3);
        plan.setPlanName("Premium");
        plan.setDescription("Premium plan");
        plan.setPrice(new BigDecimal("499.00"));
        plan.setDurationDays(30);
        plan.setStatus(CommonStatus.ACTIVE);
    }

    @Test
    void createsPendingServerSideOrderInPaise() {
        when(userService.currentUser(authentication)).thenReturn(user);
        when(planRepository.findById(3)).thenReturn(Optional.of(plan));
        when(paymentRepository.saveAndFlush(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setPaymentId(41);
            return payment;
        });
        when(gateway.createOrder(eq(49900L), eq("INR"), any(), any()))
                .thenReturn(new RazorpayGateway.CreatedOrder("order_test", 49900L, "INR"));

        CreateRazorpayOrderRequest request = new CreateRazorpayOrderRequest();
        request.setPlanId(3);
        request.setAutoRenew(true);
        RazorpayOrderResponse response = service.createOrder(authentication, request);

        assertEquals(41, response.localPaymentId());
        assertEquals("order_test", response.razorpayOrderId());
        assertEquals(49900L, response.amount());
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void rejectsInvalidSignatureWithoutFulfillingSubscription() {
        Payment payment = pendingPayment();
        when(userService.currentUser(authentication)).thenReturn(user);
        when(paymentRepository.findById(41)).thenReturn(Optional.of(payment));
        when(gateway.verifyPaymentSignature("order_test", "pay_test", "bad_signature")).thenReturn(false);

        VerifyRazorpayPaymentRequest request = verificationRequest("bad_signature");
        assertThrows(ApiException.class, () -> service.verify(authentication, request));

        verify(fulfillmentService).markFailedById(41, 7, "INVALID_SIGNATURE",
                "Razorpay payment signature is invalid");
        verify(fulfillmentService, never()).fulfillForUser(any(), any(), any(), any());
    }

    @Test
    void activatesOnlyAfterValidSignatureAndCapturedPayment() {
        Payment payment = pendingPayment();
        Subscription subscription = new Subscription();
        when(userService.currentUser(authentication)).thenReturn(user);
        when(paymentRepository.findById(41)).thenReturn(Optional.of(payment));
        when(gateway.verifyPaymentSignature("order_test", "pay_test", "valid_signature")).thenReturn(true);
        when(gateway.isPaymentCaptured("pay_test")).thenReturn(true);
        when(fulfillmentService.fulfillForUser(41, 7, "pay_test", "valid_signature"))
                .thenReturn(new PaymentVerificationResponse(payment, subscription));

        service.verify(authentication, verificationRequest("valid_signature"));

        verify(fulfillmentService).fulfillForUser(41, 7, "pay_test", "valid_signature");
    }

    @Test
    void rejectsInactivePlanBeforeCallingRazorpay() {
        plan.setStatus(CommonStatus.INACTIVE);
        when(userService.currentUser(authentication)).thenReturn(user);
        when(planRepository.findById(3)).thenReturn(Optional.of(plan));
        CreateRazorpayOrderRequest request = new CreateRazorpayOrderRequest();
        request.setPlanId(3);

        assertThrows(ApiException.class, () -> service.createOrder(authentication, request));

        verify(gateway, never()).createOrder(anyLong(), any(), any(), any());
    }

    @Test
    void missingCredentialsReturnClearConfigurationError() {
        RazorpayProperties emptyProperties = new RazorpayProperties();
        RazorpayPaymentService unconfigured = new RazorpayPaymentService(emptyProperties, gateway,
                paymentRepository, planRepository, fulfillmentService, userService);
        CreateRazorpayOrderRequest request = new CreateRazorpayOrderRequest();
        request.setPlanId(3);

        ApiException exception = assertThrows(ApiException.class,
                () -> unconfigured.createOrder(authentication, request));

        assertTrue(exception.getMessage().contains("not configured"));
    }

    @Test
    void rejectsOrderIdMismatchBeforeSignatureCheck() {
        Payment payment = pendingPayment();
        when(userService.currentUser(authentication)).thenReturn(user);
        when(paymentRepository.findById(41)).thenReturn(Optional.of(payment));
        VerifyRazorpayPaymentRequest request = verificationRequest("signature");
        request.setRazorpayOrderId("different_order");

        assertThrows(ApiException.class, () -> service.verify(authentication, request));

        verify(fulfillmentService).markFailedById(eq(41), eq(7), eq("ORDER_MISMATCH"), any());
        verify(gateway, never()).verifyPaymentSignature(any(), any(), any());
    }

    @Test
    void anotherUserCannotVerifyPayment() {
        Payment payment = pendingPayment();
        User anotherUser = new User();
        anotherUser.setUserId(8);
        when(userService.currentUser(authentication)).thenReturn(anotherUser);
        when(paymentRepository.findById(41)).thenReturn(Optional.of(payment));

        assertThrows(AccessDeniedException.class,
                () -> service.verify(authentication, verificationRequest("signature")));

        verify(gateway, never()).verifyPaymentSignature(any(), any(), any());
    }

    @Test
    void invalidWebhookSignatureNeverFulfillsPayment() {
        when(gateway.verifyWebhookSignature("{}", "invalid")).thenReturn(false);

        assertThrows(ApiException.class, () -> service.handleWebhook("{}", "invalid"));

        verify(fulfillmentService, never()).fulfillFromWebhook(any(), any());
    }

    @Test
    void capturedWebhookUsesSharedFulfillmentPath() {
        String body = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":"
                + "{\"id\":\"pay_test\",\"order_id\":\"order_test\"}}}}";
        when(gateway.verifyWebhookSignature(body, "valid")).thenReturn(true);

        service.handleWebhook(body, "valid");

        verify(fulfillmentService).fulfillFromWebhook("order_test", "pay_test");
    }

    private Payment pendingPayment() {
        Payment payment = new Payment();
        payment.setPaymentId(41);
        payment.setUserId(7);
        payment.setRazorpayOrderId("order_test");
        return payment;
    }

    private VerifyRazorpayPaymentRequest verificationRequest(String signature) {
        VerifyRazorpayPaymentRequest request = new VerifyRazorpayPaymentRequest();
        request.setLocalPaymentId(41);
        request.setRazorpayOrderId("order_test");
        request.setRazorpayPaymentId("pay_test");
        request.setRazorpaySignature(signature);
        return request;
    }
}
