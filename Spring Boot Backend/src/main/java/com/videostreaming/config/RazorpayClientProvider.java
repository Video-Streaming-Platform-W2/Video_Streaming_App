package com.videostreaming.config;

import com.razorpay.RazorpayClient;
import com.videostreaming.exception.ApiException;
import org.springframework.stereotype.Component;

@Component
public class RazorpayClientProvider {
    private final RazorpayProperties properties;
    private volatile RazorpayClient client;

    public RazorpayClientProvider(RazorpayProperties properties) {
        this.properties = properties;
    }

    public RazorpayClient getClient() {
        properties.requireCheckoutConfiguration();
        RazorpayClient current = client;
        if (current == null) {
            synchronized (this) {
                current = client;
                if (current == null) {
                    try {
                        current = new RazorpayClient(properties.getKeyId(), properties.getKeySecret());
                        client = current;
                    } catch (Exception exception) {
                        throw new ApiException("Unable to initialize Razorpay client");
                    }
                }
            }
        }
        return current;
    }
}
