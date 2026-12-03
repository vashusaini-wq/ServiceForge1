package com.serviceforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.serviceforge.data.ChatPendingReservationRepository;
import com.serviceforge.dto.ChatContextMessage;
import com.serviceforge.dto.ProposalActionRequest;
import com.serviceforge.dto.ChatTurnRequest;
import com.serviceforge.dto.ChatTurnResponse;
import com.serviceforge.model.ChatPendingReservation;
import com.serviceforge.model.PendingReservationStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ChatOrchestrator {
    private static final Set<String> ALLOWED_TOOLS = Set.of(
            "get_technician_availability", "get_part_stock", "reserve_part_for_job");

    private final OpenAiChatClient chatClient;
    private final McpStdioClient mcpClient;
    private final ChatPendingReservationRepository proposals;
    private final ObjectMapper mapper = new ObjectMapper();

    public ChatOrchestrator(OpenAiChatClient chatClient, McpStdioClient mcpClient,
                            ChatPendingReservationRepository proposals) {
        this.chatClient = chatClient;
        this.mcpClient = mcpClient;
        this.proposals = proposals;
    }

    public ChatTurnResponse turn(ChatTurnRequest request) {
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content",
                "You are ServiceForge dispatch chat. Use only the supplied tools. "
                + "Clarify missing or ambiguous jobId, SKU, or reservation quantity and call no tool. "
                + "Never describe a proposed reservation as confirmed."));
        for (ChatContextMessage context : request.getContext()) {
            messages.add(Map.of("role", context.getRole(), "content", context.getContent()));
        }
        messages.add(Map.of("role", "user", "content", request.getMessage()));

        JsonNode response;
        try {
            response = chatClient.complete(messages);
        } catch (RuntimeException exception) {
            return new ChatTurnResponse("UNCERTAIN",
                    "The chat endpoint is unavailable or misconfigured. No tool was called.", null, null);
        }

        JsonNode choice = response.path("choices").isArray() && response.path("choices").size() > 0
                ? response.path("choices").get(0) : null;
        if (choice == null) return new ChatTurnResponse("UNCERTAIN", "The chat endpoint returned no usable result.", null, null);
        JsonNode toolCalls = choice.path("message").path("tool_calls");
        if (!toolCalls.isArray() || toolCalls.isEmpty()) {
            String text = choice.path("message").path("content").asText("Please provide the missing details.");
            return new ChatTurnResponse("CLARIFICATION", text, null, null);
        }

        Map<String, Object> lastResult = null;
        for (JsonNode call : toolCalls) {
            String name = call.path("function").path("name").asText("");
            if (!ALLOWED_TOOLS.contains(name)) {
                return new ChatTurnResponse("UNCERTAIN", "The assistant requested an unsupported tool. No tool was called.", null, null);
            }
            Map<String, Object> arguments;
            try {
                arguments = mapper.readValue(call.path("function").path("arguments").asText("{}"),
                        new TypeReference<Map<String, Object>>() {});
            } catch (Exception exception) {
                return new ChatTurnResponse("CLARIFICATION", "The tool request was incomplete or invalid. Please provide the exact details.", null, null);
            }
            if ("get_technician_availability".equals(name)) {
                if (!validJobId(arguments.get("jobId"))) {
                    return new ChatTurnResponse("CLARIFICATION", "Which job ID should I check?", null, null);
                }
            } else if ("get_part_stock".equals(name)) {
                if (!(arguments.get("sku") instanceof String sku) || sku.isBlank()) {
                    return new ChatTurnResponse("CLARIFICATION", "Which exact part SKU should I check?", null, null);
                }
            } else if ("reserve_part_for_job".equals(name)) {
                if (!validJobId(arguments.get("jobId"))
                        || !(arguments.get("sku") instanceof String sku) || sku.isBlank()
                        || !(arguments.get("quantity") instanceof Number quantity)
                        || quantity.intValue() < 1 || quantity.doubleValue() != quantity.intValue()) {
                    return new ChatTurnResponse("CLARIFICATION",
                            "A reservation needs an exact job ID, SKU, and positive whole-number quantity.", null, null);
                }
                String requestId = UUID.randomUUID().toString();
                ChatPendingReservation proposal = new ChatPendingReservation(
                        requestId,
                        Long.parseLong(arguments.get("jobId").toString()),
                        arguments.get("sku").toString().trim(),
                        ((Number) arguments.get("quantity")).intValue());
                proposal = proposals.saveAndFlush(proposal);
                Map<String, Object> proposalDto = new LinkedHashMap<>();
                proposalDto.put("requestId", proposal.getRequestId());
                proposalDto.put("jobId", proposal.getJobId());
                proposalDto.put("sku", proposal.getSku());
                proposalDto.put("quantity", proposal.getQuantity());
                proposalDto.put("expiresAt", proposal.getExpiresAt().toString());
                proposalDto.put("status", "PENDING");
                return new ChatTurnResponse("PROPOSAL", "Please confirm this exact reservation.",
                        null, proposalDto);
            }
            try {
                JsonNode result = mcpClient.callTool(name, arguments);
                lastResult = mapper.convertValue(result, new TypeReference<Map<String, Object>>() {});
            } catch (RuntimeException exception) {
                return new ChatTurnResponse("UNCERTAIN",
                        "The MCP tool could not complete. No successful result was obtained.", null, null);
            }
        }
        return new ChatTurnResponse("SUCCESS", "ServiceForge returned the following result.",
                lastResult, null);
    }

    private boolean validJobId(Object value) {
        if (!(value instanceof String text)) return false;
        return text.matches("[1-9]\\d*");
    }

    @Transactional
    public ChatTurnResponse confirm(ProposalActionRequest request) {
        ChatPendingReservation proposal = proposals.findByRequestId(request.getRequestId()).orElse(null);
        if (proposal == null) return new ChatTurnResponse("NOT_FOUND", "Reservation proposal not found.", null, null);
        if (proposal.getStatus() != PendingReservationStatus.PENDING) {
            return new ChatTurnResponse("NOT_APPLICABLE", "This reservation proposal is no longer pending.", null, null);
        }
        if (proposal.getExpiresAt().isBefore(Instant.now()) || proposal.getExpiresAt().equals(Instant.now())) {
            proposal.setStatus(PendingReservationStatus.EXPIRED);
            proposals.save(proposal);
            return new ChatTurnResponse("EXPIRED", "The reservation proposal expired. No reservation was made.", null, null);
        }

        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("jobId", proposal.getJobId().toString());
        arguments.put("sku", proposal.getSku());
        arguments.put("quantity", proposal.getQuantity());
        arguments.put("confirmed", true);
        arguments.put("requestId", proposal.getRequestId());
        try {
            JsonNode result = mcpClient.callTool("reserve_part_for_job", arguments);
            Map<String, Object> resultMap = mapper.convertValue(result, new TypeReference<Map<String, Object>>() {});
            if (!"ACTIVE".equals(resultMap.get("status"))) {
                return new ChatTurnResponse("UNCERTAIN",
                        "ServiceForge did not confirm this reservation.", resultMap, null);
            }
            proposal.setResultJson(mapper.writeValueAsString(resultMap));
            proposal.setStatus(PendingReservationStatus.CONFIRMED);
            proposals.save(proposal);
            return new ChatTurnResponse("SUCCESS", "The reservation was confirmed by ServiceForge.",
                    resultMap, null);
        } catch (Exception exception) {
            // Leave PENDING on an uncertain tool result so a later retry can use the same request ID.
            return new ChatTurnResponse("UNCERTAIN",
                    "The reservation result is uncertain. The proposal will not be retried automatically.",
                    null, null);
        }
    }

    @Transactional
    public ChatTurnResponse cancel(ProposalActionRequest request) {
        ChatPendingReservation proposal = proposals.findByRequestId(request.getRequestId()).orElse(null);
        if (proposal == null) return new ChatTurnResponse("NOT_FOUND", "Reservation proposal not found.", null, null);
        if (proposal.getStatus() == PendingReservationStatus.PENDING) {
            if (proposal.getExpiresAt().isBefore(Instant.now())) proposal.setStatus(PendingReservationStatus.EXPIRED);
            else proposal.setStatus(PendingReservationStatus.CANCELED);
            proposals.save(proposal);
        }
        return new ChatTurnResponse(proposal.getStatus().name(), "The proposal was canceled or is no longer active.",
                null, null);
    }
}
