package com.serviceforge.controller;

import com.serviceforge.dto.ChatTurnRequest;
import com.serviceforge.dto.ChatTurnResponse;
import com.serviceforge.dto.ProposalActionRequest;
import com.serviceforge.service.ChatOrchestrator;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final ChatOrchestrator orchestrator;

    public ChatController(ChatOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @PostMapping("/turn")
    public ResponseEntity<ChatTurnResponse> turn(@Valid @RequestBody ChatTurnRequest request) {
        return ResponseEntity.ok(orchestrator.turn(request));
    }

    @PostMapping("/proposals/confirm")
    public ResponseEntity<ChatTurnResponse> confirm(@Valid @RequestBody ProposalActionRequest request) {
        return ResponseEntity.ok(orchestrator.confirm(request));
    }

    @PostMapping("/proposals/cancel")
    public ResponseEntity<ChatTurnResponse> cancel(@Valid @RequestBody ProposalActionRequest request) {
        return ResponseEntity.ok(orchestrator.cancel(request));
    }
}
