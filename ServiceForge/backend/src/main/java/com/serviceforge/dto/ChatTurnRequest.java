package com.serviceforge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class ChatTurnRequest {
    @NotBlank
    @Size(max = 4000)
    private String message;
    @Size(max = 20)
    private List<@NotNull @Valid ChatContextMessage> context;

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<ChatContextMessage> getContext() { return context == null ? List.of() : context; }
    public void setContext(List<ChatContextMessage> context) { this.context = context; }
}
