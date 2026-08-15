package com.videostreaming.dto;

import com.videostreaming.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public class SubscribeRequest {
    @NotNull
    private Integer planId;
    private PaymentMethod paymentMethod;
    private Boolean autoRenew = false;

    public Integer getPlanId() { return planId; }
    public void setPlanId(Integer planId) { this.planId = planId; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
    public Boolean getAutoRenew() { return autoRenew; }
    public void setAutoRenew(Boolean autoRenew) { this.autoRenew = autoRenew; }
}
