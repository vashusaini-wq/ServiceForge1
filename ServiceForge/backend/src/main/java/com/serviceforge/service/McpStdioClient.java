package com.serviceforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class McpStdioClient {
    private final String command;
    private final String serverPath;
    private final int timeoutSeconds;
    private final ObjectMapper mapper = new ObjectMapper();

    public McpStdioClient(@Value("${serviceforge.chat.mcp-command:node}") String command,
                          @Value("${serviceforge.chat.mcp-server:../mcp-server/dist/index.js}") String serverPath,
                          @Value("${serviceforge.chat.mcp-timeout-seconds:15}") int timeoutSeconds) {
        this.command = command;
        this.serverPath = serverPath;
        this.timeoutSeconds = Math.max(1, timeoutSeconds);
    }

    public JsonNode callTool(String name, Map<String, Object> arguments) {
        Process process = null;
        ExecutorService readerExecutor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "serviceforge-mcp-reader");
            thread.setDaemon(true);
            return thread;
        });
        try {
            File cwd = new File(".");
            ProcessBuilder builder = new ProcessBuilder(command, serverPath);
            builder.directory(cwd);
            builder.redirectErrorStream(false);
            process = builder.start();
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            AtomicLong id = new AtomicLong();
            writer.write(mapper.writeValueAsString(Map.of("jsonrpc", "2.0", "id", id.incrementAndGet(),
                    "method", "initialize", "params", Map.of("protocolVersion", "2024-11-05",
                            "capabilities", Map.of(), "clientInfo", Map.of("name", "serviceforge-chat", "version", "1.0.0")))) + "\n");
            writer.flush();
            JsonNode initialize = mapper.readTree(readLine(reader, readerExecutor));
            if (initialize == null || initialize.has("error")) throw new IllegalStateException("MCP initialize failed");
            writer.write(mapper.writeValueAsString(Map.of("jsonrpc", "2.0", "method", "notifications/initialized",
                    "params", Map.of())) + "\n");
            writer.write(mapper.writeValueAsString(Map.of("jsonrpc", "2.0", "id", id.incrementAndGet(),
                    "method", "tools/call", "params", Map.of("name", name, "arguments", arguments))) + "\n");
            writer.flush();
            String line;
            JsonNode response = null;
            while ((line = readLine(reader, readerExecutor)) != null) {
                JsonNode parsed = mapper.readTree(line);
                if (parsed.has("id") && parsed.get("id").longValue() == id.get()) {
                    response = parsed;
                    break;
                }
            }
            if (response == null) throw new IllegalStateException("MCP tool call timed out");
            if (response.has("error")) throw new IllegalStateException("MCP tool call failed");
            JsonNode result = response.path("result");
            if (result.path("isError").asBoolean(false)) {
                throw new IllegalStateException(result.path("content").isArray() && result.path("content").size() > 0
                        ? result.path("content").get(0).path("text").asText("MCP tool error")
                        : "MCP tool error");
            }
            return result.path("structuredContent");
        } catch (Exception exception) {
            throw new IllegalStateException("MCP process unavailable", exception);
        } finally {
            if (process != null) {
                process.destroyForcibly();
                try {
                    process.waitFor(1, TimeUnit.SECONDS);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            }
            readerExecutor.shutdownNow();
        }
    }

    private String readLine(BufferedReader reader, ExecutorService executor)
            throws InterruptedException, ExecutionException, TimeoutException {
        Future<String> read = executor.submit(reader::readLine);
        return read.get(timeoutSeconds, TimeUnit.SECONDS);
    }
}
