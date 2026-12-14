package com.example.demo.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class GeminiTextGenerator implements AiTextGenerator {
    private static final Logger log = LoggerFactory.getLogger(GeminiTextGenerator.class);

    private final ChatClient chatClient;
    private final boolean configured;
    private final long timeoutSeconds;

    public GeminiTextGenerator(ChatClient.Builder builder,
                               @Value("${spring.ai.google.genai.api-key:}") String apiKey,
                               @Value("${nestfinder.ai.timeout-seconds:20}") long timeoutSeconds) {
        this.chatClient = builder.build();
        this.configured = apiKey != null && !apiKey.isBlank() && !"not-configured".equals(apiKey);
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public String generate(String systemPrompt, String userPrompt) {
        if (!configured) {
            throw new AiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI assistant is not configured.");
        }
        try {
            return CompletableFuture
                    .supplyAsync(() -> chatClient.prompt().system(systemPrompt).user(userPrompt).call().content())
                    .get(timeoutSeconds, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            throw new AiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI service timed out. Please try again.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI request was interrupted.", e);
        } catch (ExecutionException e) {
            if (isRateLimit(e)) {
                throw new AiException(HttpStatus.TOO_MANY_REQUESTS,
                        "The AI service is busy right now. Please try again shortly.", e);
            }
            log.warn("Gemini call failed: {}", e.getCause() == null ? e.getMessage() : e.getCause().getClass().getName());
            throw new AiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI service is currently unavailable.", e);
        }
    }

    static boolean isRateLimit(Throwable t) {
        for (Throwable c = t; c != null; c = c.getCause()) {
            if (c instanceof com.google.genai.errors.ApiException api && api.code() == 429) return true;
            String m = c.getMessage();
            if (m != null && (m.contains("RESOURCE_EXHAUSTED") || m.contains("429"))) return true;
            if (c.getCause() == c) break;
        }
        return false;
    }
}
