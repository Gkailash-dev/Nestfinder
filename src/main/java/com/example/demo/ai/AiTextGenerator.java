package com.example.demo.ai;

/** Port to the LLM, so tests can mock it. Throws AiException on failure. */
public interface AiTextGenerator {
    String generate(String systemPrompt, String userPrompt);
}
