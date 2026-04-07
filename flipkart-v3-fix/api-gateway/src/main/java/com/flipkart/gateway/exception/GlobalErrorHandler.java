package com.flipkart.gateway.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeoutException;

@Slf4j
@Component
@Order(-2)
@RequiredArgsConstructor
public class GlobalErrorHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {

        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }

        HttpStatus status = resolveStatus(ex);

        String traceId = exchange.getRequest()
                .getHeaders()
                .getFirst("X-Request-Id");

        String path = exchange.getRequest().getPath().value();
        String method = exchange.getRequest().getMethod() != null
                ? exchange.getRequest().getMethod().name()
                : "UNKNOWN";

        logByStatus(status, method, path, traceId, ex);

        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", resolveSafeMessage(status));
        body.put("method", method);
        body.put("path", path);
        body.put("traceId", traceId);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (Exception e) {
            bytes = "{\"status\":500}".getBytes(StandardCharsets.UTF_8);
        }

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders()
                .setContentType(MediaType.APPLICATION_JSON);

        return exchange.getResponse()
                .writeWith(Mono.just(
                        exchange.getResponse()
                                .bufferFactory()
                                .wrap(bytes)
                ));
    }

    private HttpStatus resolveStatus(Throwable ex) {

        if (ex instanceof ResponseStatusException rse) {
            return HttpStatus.valueOf(rse.getStatusCode().value());
        }

        if (ex instanceof TimeoutException) {
            return HttpStatus.GATEWAY_TIMEOUT; // 504
        }

        if (ex instanceof ConnectException) {
            return HttpStatus.BAD_GATEWAY; // 502
        }

        String name = ex.getClass().getSimpleName();

        if (name.contains("CallNotPermittedException")) {
            return HttpStatus.SERVICE_UNAVAILABLE; // Circuit breaker open
        }

        if (name.contains("RateLimit")) {
            return HttpStatus.TOO_MANY_REQUESTS; // 429
        }

        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private void logByStatus(HttpStatus status,
                             String method,
                             String path,
                             String traceId,
                             Throwable ex) {

        if (status.is4xxClientError()) {
            log.warn("Client error | {} {} | status={} | traceId={}",
                    method, path, status.value(), traceId);
        } else {
            log.error("Server error | {} {} | status={} | traceId={}",
                    method, path, status.value(), traceId, ex);
        }
    }

    private String resolveSafeMessage(HttpStatus status) {

        return switch (status) {
            case UNAUTHORIZED -> "Authentication failed";
            case FORBIDDEN -> "Access denied";
            case NOT_FOUND -> "Resource not found";
            case TOO_MANY_REQUESTS -> "Too many requests";
            case BAD_GATEWAY -> "Upstream service unavailable";
            case GATEWAY_TIMEOUT -> "Upstream service timeout";
            case SERVICE_UNAVAILABLE -> "Service temporarily unavailable";
            default -> "Unexpected server error";
        };
    }
}