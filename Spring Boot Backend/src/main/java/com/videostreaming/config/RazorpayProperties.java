package com.videostreaming.config;

import com.videostreaming.exception.ApiException;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "razorpay")
public class RazorpayProperties {
    private String keyId;
    private String keySecret;
    private String webhookSecret;
    private String currency = "INR";

    public void requireCheckoutConfiguration() {
        if (isBlank(keyId) || isBlank(keySecret)) {
            throw new ApiException("Razorpay checkout is not configured on the server");
        }
    }

    public void requireWebhookConfiguration() {
        if (isBlank(webhookSecret)) {
            throw new ApiException("Razorpay webhook is not configured on the server");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public String getKeyId() { return keyId; }
    public void setKeyId(String keyId) { this.keyId = keyId; }
    public String getKeySecret() { return keySecret; }
    public void setKeySecret(String keySecret) { this.keySecret = keySecret; }
    public String getWebhookSecret() { return webhookSecret; }
    public void setWebhookSecret(String webhookSecret) { this.webhookSecret = webhookSecret; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
}
