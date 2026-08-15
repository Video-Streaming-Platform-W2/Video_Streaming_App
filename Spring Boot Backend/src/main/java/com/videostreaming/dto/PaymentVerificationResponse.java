package com.videostreaming.dto;

import com.videostreaming.entity.Payment;
import com.videostreaming.entity.Subscription;

public record PaymentVerificationResponse(Payment payment, Subscription subscription) {
}
