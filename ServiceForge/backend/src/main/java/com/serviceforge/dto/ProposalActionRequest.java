package com.serviceforge.dto;

import jakarta.validation.constraints.NotBlank;

public class ProposalActionRequest {
    @NotBlank
    private String requestId;
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
}
