package com.flipkart.gateway.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.HashMap;
import java.util.Set;

@Slf4j
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    private final Set<String> allowedServices = Set.of(
            "order",
            "payment",
            "inventory",
            "cart",
            "notification"
    );

    @Value("${gateway.fallback.retry-after-seconds:30}")
    private int retryAfterSeconds;

    @GetMapping("/{service}")
    public Mono<Object> fallback(@PathVariable String service,
                                 ServerWebExchange exchange) {

        if (!allowedServices.contains(service.toLowerCase())) {
            log.warn("Invalid fallback service requested: {}", service);
            exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);
            return Mono.empty();
        }

        exchange.getResponse().setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
        exchange.getResponse().getHeaders()
                .setContentType(MediaType.APPLICATION_JSON);
        exchange.getResponse().getHeaders()
                .set("Retry-After", String.valueOf(retryAfterSeconds));

        String traceId = exchange.getRequest()
                .getHeaders()
                .getFirst("X-Request-Id");

        log.error("Circuit breaker fallback triggered for service={} traceId={}",
                service, traceId);

        HashMap<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", 503);
        body.put("error", "Service Unavailable");
        body.put("service", service);
        body.put("message", "Service temporarily unavailable");
        body.put("path", exchange.getRequest().getURI().getPath());
        body.put("traceId", traceId);

        return Mono.just(body);
    }
}