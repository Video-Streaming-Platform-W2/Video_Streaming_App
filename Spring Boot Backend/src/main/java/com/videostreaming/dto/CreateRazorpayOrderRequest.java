package com.videostreaming.dto;

import jakarta.validation.constraints.NotNull;

public class CreateRazorpayOrderRequest {
    @NotNull
    private Integer planId;
    private Boolean autoRenew = false;

    public Integer getPlanId() { return planId; }
    public void setPlanId(Integer planId) { this.planId = planId; }
    public Boolean getAutoRenew() { return autoRenew; }
    public void setAutoRenew(Boolean autoRenew) { this.autoRenew = autoRenew; }
}
