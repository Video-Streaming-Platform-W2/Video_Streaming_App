package com.videostreaming.dto;

public record RazorpayOrderResponse(
        Integer localPaymentId,
        String razorpayOrderId,
        String keyId,
        long amount,
        String currency,
        Integer planId,
        String planName,
        String description,
        String prefillName,
        String prefillEmail,
        String prefillContact) {
}
