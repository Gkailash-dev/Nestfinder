package com.example.demo.ai;

import java.util.List;

public record AIPropertyResponse(String message, int totalResults, List<PropertyResponse> properties,
                                 String conversationId) {}
