package com.serviceforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiChatClient {
    private static final int MAX_OUTPUT_TOKENS = 1024;

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper;
    private final String url;
    private final String model;
    private final String apiKey;

    @Autowired
    public OpenAiChatClient(@Value("${serviceforge.chat.url:}") String url,
                            @Value("${serviceforge.chat.model:}") String model,
                            @Value("${serviceforge.chat.api-key:}") String apiKey,
                            @Value("${serviceforge.chat.timeout-seconds:30}") int timeoutSeconds) {
        this(url, model, apiKey, createRestTemplate(timeoutSeconds));
    }

    OpenAiChatClient(String url, String model, String apiKey, RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.mapper = new ObjectMapper();
        this.url = url;
        this.model = model;
        this.apiKey = apiKey;
    }

    private static RestTemplate createRestTemplate(int timeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutSeconds * 1000);
        factory.setReadTimeout(timeoutSeconds * 1000);
        return new RestTemplate(factory);
    }

    public JsonNode complete(List<Map<String, Object>> messages) {
        if (url == null || url.isBlank() || model == null || model.isBlank()) {
            throw new IllegalStateException("Chat endpoint is not configured");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("max_tokens", MAX_OUTPUT_TOKENS);
        body.put("messages", messages);
        body.put("tools", toolDefinitions());
        body.put("tool_choice", "auto");
        body.put("temperature", 0);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (apiKey != null && !apiKey.isBlank()) headers.setBearerAuth(apiKey);
        try {
            String json = mapper.writeValueAsString(body);
            return mapper.readTree(restTemplate.postForObject(url, new HttpEntity<>(json, headers), String.class));
        } catch (Exception exception) {
            throw new IllegalStateException("Chat endpoint call failed", exception);
        }
    }

    private List<Map<String, Object>> toolDefinitions() {
        List<Map<String, Object>> tools = new ArrayList<>();
        tools.add(tool("get_technician_availability", "Check technician availability for an existing job.",
                Map.of("type", "object", "properties", Map.of(
                        "jobId", Map.of("type", "string"),
                        "technicianId", Map.of("type", "integer"),
                        "skill", Map.of("type", "string")),
                        "required", List.of("jobId"))));
        tools.add(tool("get_part_stock", "Check live stock for an exact SKU in an existing scheduled job.",
                Map.of("type", "object", "properties",
                        Map.of("jobId", Map.of("type", "string"),
                                "sku", Map.of("type", "string")),
                        "required", List.of("jobId", "sku"))));
        tools.add(tool("reserve_part_for_job", "Propose a reservation for explicit human confirmation; do not reserve it.",
                Map.of("type", "object", "properties", Map.of(
                        "jobId", Map.of("type", "string"),
                        "sku", Map.of("type", "string"),
                        "quantity", Map.of("type", "integer", "minimum", 1)),
                        "required", List.of("jobId", "sku", "quantity"))));
        return tools;
    }

    private Map<String, Object> tool(String name, String description, Map<String, Object> schema) {
        return Map.of("type", "function", "function",
                Map.of("name", name, "description", description, "parameters", schema));
    }
}
