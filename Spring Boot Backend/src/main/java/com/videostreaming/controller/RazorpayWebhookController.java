package com.videostreaming.controller;

import com.videostreaming.dto.ApiResponse;
import com.videostreaming.service.RazorpayPaymentService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments/razorpay")
public class RazorpayWebhookController {
    private final RazorpayPaymentService paymentService;

    public RazorpayWebhookController(RazorpayPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/webhook")
    public ApiResponse<Void> webhook(@RequestBody String rawBody,
                                     @RequestHeader("X-Razorpay-Signature") String signature) {
        paymentService.handleWebhook(rawBody, signature);
        return ApiResponse.success("Webhook processed", null);
    }
}
