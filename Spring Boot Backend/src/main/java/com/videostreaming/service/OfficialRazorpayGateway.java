package com.videostreaming.service;

import com.razorpay.Order;
import com.razorpay.Payment;
import com.razorpay.Utils;
import com.videostreaming.config.RazorpayProperties;
import com.videostreaming.config.RazorpayClientProvider;
import com.videostreaming.exception.ApiException;
import java.util.Map;
import org.json.JSONObject;
import org.springframework.stereotype.Component;

@Component
public class OfficialRazorpayGateway implements RazorpayGateway {
    private final RazorpayProperties properties;
    private final RazorpayClientProvider clientProvider;

    public OfficialRazorpayGateway(RazorpayProperties properties, RazorpayClientProvider clientProvider) {
        this.properties = properties;
        this.clientProvider = clientProvider;
    }

    @Override
    public CreatedOrder createOrder(long amount, String currency, String receipt, Map<String, String> notes) {
        try {
            JSONObject request = new JSONObject();
            request.put("amount", amount);
            request.put("currency", currency);
            request.put("receipt", receipt);
            request.put("notes", new JSONObject(notes));
            Order order = clientProvider.getClient().orders.create(request);
            return new CreatedOrder(order.get("id"), ((Number) order.get("amount")).longValue(), order.get("currency"));
        } catch (Exception exception) {
            throw new ApiException("Unable to create Razorpay order. Please try again.");
        }
    }

    @Override
    public boolean verifyPaymentSignature(String orderId, String paymentId, String signature) {
        try {
            properties.requireCheckoutConfiguration();
            JSONObject attributes = new JSONObject();
            attributes.put("razorpay_order_id", orderId);
            attributes.put("razorpay_payment_id", paymentId);
            attributes.put("razorpay_signature", signature);
            return Utils.verifyPaymentSignature(attributes, properties.getKeySecret());
        } catch (Exception exception) {
            return false;
        }
    }

    @Override
    public boolean verifyWebhookSignature(String rawBody, String signature) {
        try {
            properties.requireWebhookConfiguration();
            return Utils.verifyWebhookSignature(rawBody, signature, properties.getWebhookSecret());
        } catch (Exception exception) {
            return false;
        }
    }

    @Override
    public boolean isPaymentCaptured(String paymentId) {
        try {
            Payment payment = clientProvider.getClient().payments.fetch(paymentId);
            return "captured".equalsIgnoreCase(payment.get("status"));
        } catch (Exception exception) {
            throw new ApiException("Unable to confirm the payment capture status");
        }
    }

}
