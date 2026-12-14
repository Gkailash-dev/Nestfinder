package com.example.demo.ai;

import com.example.demo.CoustomOauth2Successhandler;
import com.example.demo.CustomUserDetailServices;
import com.example.demo.WebSecurityConfigration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AIPropertyController.class)
@Import({WebSecurityConfigration.class, AiExceptionHandler.class, RateLimiter.class})
class AIPropertyControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean AIPropertyService service;
    @MockitoBean CustomUserDetailServices userDetailServices;
    @MockitoBean CoustomOauth2Successhandler successHandler;

    @Test void publicEndpointReturnsExpectedShapeWithoutLogin() throws Exception {
        when(service.search(any(), eq("anonymous"))).thenReturn(new AIPropertyResponse("I found matching properties.", 0, List.of(), "c1"));
        mvc.perform(post("/api/ai/property-search").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"shop in chennai\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("I found matching properties."))
                .andExpect(jsonPath("$.totalResults").value(0))
                .andExpect(jsonPath("$.properties").isArray());
    }

    @Test void blankMessageIs400() throws Exception {
        when(service.search(any(), any())).thenThrow(new AiException(HttpStatus.BAD_REQUEST, "Please enter a message"));
        mvc.perform(post("/api/ai/property-search").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Please enter a message"));
    }

    @Test void malformedBodyIs400() throws Exception {
        mvc.perform(post("/api/ai/property-search").contentType(MediaType.APPLICATION_JSON).content("{nope"))
                .andExpect(status().isBadRequest());
    }

    @Test void geminiFailureAndRateLimitStatusesArePassedThrough() throws Exception {
        when(service.search(any(), any())).thenThrow(new AiException(HttpStatus.SERVICE_UNAVAILABLE, "down"));
        mvc.perform(post("/api/ai/property-search").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"x\"}"))
                .andExpect(status().isServiceUnavailable());
        org.mockito.Mockito.reset(service);
        when(service.search(any(), any())).thenThrow(new AiException(HttpStatus.TOO_MANY_REQUESTS, "busy"));
        mvc.perform(post("/api/ai/property-search").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"x\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test void unknownConversationIs404() throws Exception {
        when(service.search(any(), any())).thenThrow(new AiException(HttpStatus.NOT_FOUND, "Conversation not found or expired."));
        mvc.perform(post("/api/ai/property-search").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"x\",\"conversationId\":\"zzz\"}"))
                .andExpect(status().isNotFound());
    }

    @Test void otherApiPathsStayProtected() throws Exception {
        mvc.perform(post("/api/ai/other")).andExpect(status().isUnauthorized());
    }

    @Test void perClientRateLimitKicksIn() throws Exception {
        when(service.search(any(), any())).thenReturn(new AIPropertyResponse("ok", 0, List.of(), null));
        int last = 0;
        for (int i = 0; i < RateLimiter.LIMIT + 1; i++) {
            last = mvc.perform(post("/api/ai/property-search").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"x\"}").with(r -> { r.setRemoteAddr("10.9.9.9"); return r; }))
                    .andReturn().getResponse().getStatus();
        }
        org.junit.jupiter.api.Assertions.assertEquals(429, last);
    }
}
