package com.example.demo.ai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GeminiTextGeneratorTest {
    @Test void missingApiKeyGives503WithoutCallingGemini() {
        var builder = mock(ChatClient.Builder.class);
        when(builder.build()).thenReturn(mock(ChatClient.class));
        var gen = new GeminiTextGenerator(builder, "", 5);
        var e = assertThrows(AiException.class, () -> gen.generate("s", "u"));
        assertEquals(503, e.getStatus().value());
    }

    @Test void detectsRateLimitInCauseChain() {
        assertTrue(GeminiTextGenerator.isRateLimit(new RuntimeException("wrap", new RuntimeException("429 RESOURCE_EXHAUSTED quota"))));
        assertFalse(GeminiTextGenerator.isRateLimit(new RuntimeException("boom")));
    }
}
