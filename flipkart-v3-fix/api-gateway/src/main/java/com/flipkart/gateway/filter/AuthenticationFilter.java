package com.flipkart.gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flipkart.gateway.util.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.*;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class AuthenticationFilter
        extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    private static final String ACTIVE_SESSION_PREFIX = "active:session:";
    private static final String BLACKLIST_PREFIX = "blacklist:token:";

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    @Autowired
    public AuthenticationFilter(JwtUtil jwtUtil,
                                ObjectMapper objectMapper,
                                StringRedisTemplate redisTemplate) {
        super(Config.class);
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public GatewayFilter apply(Config config) {

        return (exchange, chain) -> {

            String path = exchange.getRequest().getURI().getPath();

            // OPTIONS bypass
            if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS) {
                return chain.filter(exchange);
            }

            // 🔒 JWT VALIDATION (kept for later use)
            String authHeader = exchange.getRequest()
                    .getHeaders()
                    .getFirst(HttpHeaders.AUTHORIZATION);

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return unauthorized(exchange, "Missing token");
            }

            String token = authHeader.substring(7);

            Claims claims;
            try {
                claims = jwtUtil.validateAndExtract(token);
            } catch (Exception ex) {
                log.error("JWT validation failed", ex);
                return unauthorized(exchange, "Invalid token");
            }

            String userId = claims.getSubject();

            try {
                String storedToken = redisTemplate.opsForValue()
                        .get(ACTIVE_SESSION_PREFIX + userId);

                if (storedToken == null) {
                    log.warn("Redis session missing for userId={}", userId);
                } else if (!storedToken.equals(token)) {
                    log.warn("Token mismatch for userId={}", userId);
                }

                Boolean isBlacklisted = redisTemplate.hasKey(BLACKLIST_PREFIX + token);

                if (Boolean.TRUE.equals(isBlacklisted)) {
                    return unauthorized(exchange, "Token revoked");
                }

            } catch (Exception e) {
                log.error("Redis failure — continuing request", e);
            }

            String email = safeClaim(claims, "email");
            String role = safeClaim(claims, "role");
            String firstName = safeClaim(claims, "firstName");
            String lastName = safeClaim(claims, "lastName");

            String fullName = (firstName + " " + lastName).trim();

            ServerHttpRequest mutatedRequest = exchange.getRequest()
                    .mutate()
                    .header("X-User-Id", userId)
                    .header("X-User-Email", email)
                    .header("X-User-Role", role)
                    .header("X-User-Name", fullName)
                    .build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        };
    }

    private String safeClaim(Claims claims, String key) {
        try {
            String value = claims.get(key, String.class);
            return value != null ? value : "";
        } catch (Exception e) {
            return "";
        }
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {

        ServerHttpResponse response = exchange.getResponse();

        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", 401);
        body.put("error", "Unauthorized");
        body.put("message", message);

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(body);
            return response.writeWith(
                    Mono.just(response.bufferFactory().wrap(bytes))
            );
        } catch (Exception e) {
            return response.setComplete();
        }
    }

    public static class Config {}
}