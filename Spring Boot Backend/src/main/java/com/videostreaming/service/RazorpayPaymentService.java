package com.videostreaming.service;

import com.videostreaming.config.RazorpayProperties;
import com.videostreaming.dto.CreateRazorpayOrderRequest;
import com.videostreaming.dto.PaymentVerificationResponse;
import com.videostreaming.dto.RazorpayOrderResponse;
import com.videostreaming.dto.SubscribeRequest;
import com.videostreaming.dto.VerifyRazorpayPaymentRequest;
import com.videostreaming.entity.CommonStatus;
import com.videostreaming.entity.Payment;
import com.videostreaming.entity.PaymentMethod;
import com.videostreaming.entity.PaymentStatus;
import com.videostreaming.entity.SubscriptionPlan;
import com.videostreaming.entity.User;
import com.videostreaming.exception.ApiException;
import com.videostreaming.repository.PaymentRepository;
import com.videostreaming.repository.SubscriptionPlanRepository;
import java.math.RoundingMode;
import java.util.Map;
import java.util.UUID;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class RazorpayPaymentService {
    private static final Logger LOGGER = LoggerFactory.getLogger(RazorpayPaymentService.class);

    private final RazorpayProperties properties;
    private final RazorpayGateway gateway;
    private final PaymentRepository paymentRepository;
    private final SubscriptionPlanRepository planRepository;
    private final PaymentFulfillmentService fulfillmentService;
    private final UserService userService;

    public RazorpayPaymentService(RazorpayProperties properties, RazorpayGateway gateway,
                                  PaymentRepository paymentRepository,
                                  SubscriptionPlanRepository planRepository,
                                  PaymentFulfillmentService fulfillmentService,
                                  UserService userService) {
        this.properties = properties;
        this.gateway = gateway;
        this.paymentRepository = paymentRepository;
        this.planRepository = planRepository;
        this.fulfillmentService = fulfillmentService;
        this.userService = userService;
    }

    public RazorpayOrderResponse createOrder(Authentication authentication, CreateRazorpayOrderRequest request) {
        properties.requireCheckoutConfiguration();
        User user = userService.currentUser(authentication);
        SubscriptionPlan plan = planRepository.findById(request.getPlanId())
                .filter(candidate -> candidate.getStatus() == CommonStatus.ACTIVE)
                .orElseThrow(() -> new ApiException("Active subscription plan not found"));
        if (plan.getPrice() == null || plan.getPrice().signum() <= 0) {
            throw new ApiException("Subscription plan price must be greater than zero");
        }
        long amountPaise;
        try {
            amountPaise = plan.getPrice().movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
        } catch (ArithmeticException exception) {
            throw new ApiException("Subscription plan price is invalid");
        }

        Payment payment = new Payment();
        payment.setUserId(user.getUserId());
        payment.setPlanId(plan.getPlanId());
        payment.setAutoRenew(Boolean.TRUE.equals(request.getAutoRenew()));
        payment.setAmount(plan.getPrice());
        payment.setCurrency(properties.getCurrency());
        payment.setPaymentMethod(PaymentMethod.RAZORPAY);
        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setReceipt("sub_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24));
        Payment savedPayment = paymentRepository.saveAndFlush(payment);

        try {
            RazorpayGateway.CreatedOrder order = gateway.createOrder(amountPaise, properties.getCurrency(),
                    savedPayment.getReceipt(), Map.of(
                            "local_payment_id", savedPayment.getPaymentId().toString(),
                            "user_id", user.getUserId().toString(),
                            "plan_id", plan.getPlanId().toString()));
            if (order.id() == null || order.id().isBlank() || order.amount() != amountPaise
                    || !properties.getCurrency().equalsIgnoreCase(order.currency())) {
                throw new ApiException("Razorpay returned an invalid order response");
            }
            savedPayment.setRazorpayOrderId(order.id());
            paymentRepository.save(savedPayment);
            LOGGER.info("Created Razorpay order orderId={} localPaymentId={}", order.id(), savedPayment.getPaymentId());
            return new RazorpayOrderResponse(savedPayment.getPaymentId(), order.id(), properties.getKeyId(),
                    order.amount(), order.currency(), plan.getPlanId(), plan.getPlanName(), plan.getDescription(),
                    user.getFullName(), user.getEmail(), user.getMobile());
        } catch (RuntimeException exception) {
            fulfillmentService.markFailedById(savedPayment.getPaymentId(), user.getUserId(),
                    "ORDER_CREATION_FAILED", "Razorpay order creation failed");
            throw exception;
        }
    }

    public RazorpayOrderResponse createOrder(Authentication authentication, SubscribeRequest request) {
        CreateRazorpayOrderRequest orderRequest = new CreateRazorpayOrderRequest();
        orderRequest.setPlanId(request.getPlanId());
        orderRequest.setAutoRenew(request.getAutoRenew());
        return createOrder(authentication, orderRequest);
    }

    public PaymentVerificationResponse verify(Authentication authentication, VerifyRazorpayPaymentRequest request) {
        User user = userService.currentUser(authentication);
        Payment payment = paymentRepository.findById(request.getLocalPaymentId())
                .orElseThrow(() -> new ApiException("Payment order not found"));
        if (!payment.getUserId().equals(user.getUserId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Payment order does not belong to logged in user");
        }
        if (payment.getPaymentStatus() == PaymentStatus.FAILED) {
            throw new ApiException("Failed payment cannot be verified again; create a new payment order");
        }
        if (payment.getPaymentStatus() == PaymentStatus.REFUNDED) {
            throw new ApiException("Refunded payment cannot be verified");
        }
        if (payment.getRazorpayOrderId() == null
                || !payment.getRazorpayOrderId().equals(request.getRazorpayOrderId())) {
            fulfillmentService.markFailedById(payment.getPaymentId(), user.getUserId(),
                    "ORDER_MISMATCH", "Razorpay order does not match the server order");
            throw new ApiException("Payment verification failed");
        }
        if (!gateway.verifyPaymentSignature(payment.getRazorpayOrderId(), request.getRazorpayPaymentId(),
                request.getRazorpaySignature())) {
            fulfillmentService.markFailedById(payment.getPaymentId(), user.getUserId(),
                    "INVALID_SIGNATURE", "Razorpay payment signature is invalid");
            throw new ApiException("Payment signature verification failed");
        }
        if (!gateway.isPaymentCaptured(request.getRazorpayPaymentId())) {
            throw new ApiException("Payment is not captured yet");
        }
        LOGGER.info("Verified Razorpay payment paymentId={} orderId={}", request.getRazorpayPaymentId(),
                payment.getRazorpayOrderId());
        return fulfillmentService.fulfillForUser(payment.getPaymentId(), user.getUserId(),
                request.getRazorpayPaymentId(), request.getRazorpaySignature());
    }

    public void handleWebhook(String rawBody, String signature) {
        properties.requireWebhookConfiguration();
        if (signature == null || signature.isBlank() || !gateway.verifyWebhookSignature(rawBody, signature)) {
            throw new ApiException("Invalid Razorpay webhook signature");
        }
        JSONObject payload = new JSONObject(rawBody);
        String event = payload.optString("event");
        if (!"payment.captured".equals(event) && !"payment.failed".equals(event)) {
            return;
        }
        JSONObject payment = payload.getJSONObject("payload").getJSONObject("payment").getJSONObject("entity");
        String orderId = payment.optString("order_id");
        String paymentId = payment.optString("id");
        if (orderId.isBlank()) {
            throw new ApiException("Webhook payment order ID is missing");
        }
        if ("payment.captured".equals(event)) {
            fulfillmentService.fulfillFromWebhook(orderId, paymentId);
        } else {
            fulfillmentService.markFailedByOrderId(orderId, paymentId,
                    payment.optString("error_code", "PAYMENT_FAILED"),
                    payment.optString("error_description", "Razorpay payment failed"));
        }
        LOGGER.info("Processed Razorpay webhook event={} orderId={}", event, orderId);
    }
}
