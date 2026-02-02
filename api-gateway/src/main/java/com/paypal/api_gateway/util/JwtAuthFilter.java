package com.paypal.api_gateway.util;

import com.paypal.api_gateway.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);

    private static final List<String> PUBLIC_PATHS = List.of(
            "/auth/signup",
            "/auth/login"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        String normalizedPath = path.replaceAll("/+$", "");

        log.info("Incoming request path: {}", path);

        // Skip JWT check for public paths
        if (PUBLIC_PATHS.contains(normalizedPath)) {
            log.info("Public path accessed: {}. Skipping JWT check.", path);
            return chain.filter(exchange)
                    .doOnSubscribe(s -> log.info("Proceeding without check"))
                    .doOnSuccess(v -> log.info("Successfully passed public path"))
                    .doOnError(e -> log.error("Error occurred while processing public path", e));
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        log.info("Authorization header: {}", authHeader);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or invalid Authorization header. Returning 401.");
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        try {
            // Validate token
            String token = authHeader.substring(7);
            Claims claims = JwtUtil.validateToken(token);

            log.info("JWT validated successfully. Subject: {}", claims.getSubject());

            // Forward the Authorization header and add custom header
            ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token) // forward token
                    .header("X-User-Email", claims.getSubject())         // optional extra info
                    .build();

            ServerWebExchange mutatedExchange = exchange.mutate()
                    .request(mutatedRequest)
                    .build();

            return chain.filter(mutatedExchange)
                    .doOnSubscribe(s -> log.info("Proceeding to downstream service"))
                    .doOnSuccess(v -> log.info("Request successfully processed downstream"))
                    .doOnError(e -> log.error("Error occurred while forwarding request", e));

        } catch (Exception e) {
            log.error("JWT validation failed: {}", e.getMessage());
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
