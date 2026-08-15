package com.videostreaming.service;

import java.util.Map;

public interface RazorpayGateway {
    record CreatedOrder(String id, long amount, String currency) { }

    CreatedOrder createOrder(long amount, String currency, String receipt, Map<String, String> notes);
    boolean verifyPaymentSignature(String orderId, String paymentId, String signature);
    boolean verifyWebhookSignature(String rawBody, String signature);
    boolean isPaymentCaptured(String paymentId);
}
