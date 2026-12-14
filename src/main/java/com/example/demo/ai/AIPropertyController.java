package com.example.demo.ai;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AIPropertyController {
    private final AIPropertyService service;
    private final RateLimiter rateLimiter;

    public AIPropertyController(AIPropertyService service, RateLimiter rateLimiter) {
        this.service = service;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/property-search")
    public AIPropertyResponse propertySearch(@RequestBody(required = false) AIPropertyRequest request,
                                             Authentication authentication, HttpServletRequest http) {
        String owner = (authentication == null || authentication instanceof AnonymousAuthenticationToken
                || !authentication.isAuthenticated()) ? "anonymous" : "user:" + authentication.getName();
        if (!rateLimiter.tryAcquire(owner.equals("anonymous") ? "ip:" + http.getRemoteAddr() : owner)) {
            throw new AiException(HttpStatus.TOO_MANY_REQUESTS, "Too many requests. Please wait a minute and try again.");
        }
        return service.search(request, owner);
    }
}
