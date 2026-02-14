package com.platform.security.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.response.ApiResponse;
import com.platform.security.PlatformAuthenticationToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProvider rateLimitProvider;
    private final RateLimitProperties properties;
    private final ObjectMapper objectMapper;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (!properties.isEnabled()) {
            chain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        if (isExcluded(path)) {
            chain.doFilter(request, response);
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof PlatformAuthenticationToken pat)) {
            chain.doFilter(request, response);
            return;
        }

        Long userId = pat.getUserId();
        Long tenantId = pat.getTenantId();

        try {
            // Per-user rate limit
            String userKey = "rate_limit:user:" + tenantId + ":" + userId;
            int userCapacity = properties.getRequestsPerMinutePerUser() + properties.getBurstCapacity();
            double userRefillRate = properties.getRequestsPerMinutePerUser() / 60.0;
            RateLimitDecision userDecision = rateLimitProvider.checkLimit(userKey, userCapacity, userRefillRate);

            if (!userDecision.isAllowed()) {
                writeRateLimitResponse(response, userDecision);
                return;
            }

            // Per-tenant rate limit
            String tenantKey = "rate_limit:tenant:" + tenantId;
            int tenantCapacity = properties.getRequestsPerMinutePerTenant() + properties.getBurstCapacity();
            double tenantRefillRate = properties.getRequestsPerMinutePerTenant() / 60.0;
            RateLimitDecision tenantDecision = rateLimitProvider.checkLimit(tenantKey, tenantCapacity, tenantRefillRate);

            if (!tenantDecision.isAllowed()) {
                writeRateLimitResponse(response, tenantDecision);
                return;
            }

            response.setHeader("X-RateLimit-Limit", String.valueOf(properties.getRequestsPerMinutePerUser()));
            response.setHeader("X-RateLimit-Remaining", String.valueOf(userDecision.getRemaining()));
        } catch (Exception e) {
            // Fail-open: if rate limit check fails, allow the request through
            log.warn("Rate limit check failed (allowing request): {}", e.getMessage());
        }

        chain.doFilter(request, response);
    }

    private void writeRateLimitResponse(HttpServletResponse response, RateLimitDecision decision) throws IOException {
        response.setStatus(429);
        response.setContentType("application/json");
        response.setHeader("Retry-After", String.valueOf(decision.getRetryAfterSeconds()));
        response.setHeader("X-RateLimit-Limit", String.valueOf(decision.getLimit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.getRemaining()));
        ApiResponse<Void> body = ApiResponse.error("RATE_LIMIT_EXCEEDED",
                "Too many requests. Please retry after " + decision.getRetryAfterSeconds() + " seconds.");
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }

    private boolean isExcluded(String path) {
        return Arrays.stream(properties.getExcludedPaths())
                .anyMatch(pattern -> pathMatcher.match(pattern, path));
    }
}
