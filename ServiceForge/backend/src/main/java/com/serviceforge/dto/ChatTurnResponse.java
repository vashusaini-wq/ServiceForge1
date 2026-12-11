package com.serviceforge.dto;

import java.util.Map;

public class ChatTurnResponse {
    private String status;
    private String message;
    private Map<String, Object> result;
    private Map<String, Object> proposal;

    public ChatTurnResponse() {}
    public ChatTurnResponse(String status, String message, Map<String, Object> result, Map<String, Object> proposal) {
        this.status = status; this.message = message; this.result = result; this.proposal = proposal;
    }
    public String getStatus() { return status; }
    public String getMessage() { return message; }
    public Map<String, Object> getResult() { return result; }
    public Map<String, Object> getProposal() { return proposal; }
}
