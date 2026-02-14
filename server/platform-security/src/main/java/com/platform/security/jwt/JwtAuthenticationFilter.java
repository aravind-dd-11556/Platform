package com.platform.security.jwt;

import com.platform.common.context.TenantContext;
import com.platform.security.PlatformAuthenticationToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;

    private static final Set<String> PASSWORD_EXPIRED_ALLOWED_PATHS = Set.of(
            "/api/v1/auth/change-password",
            "/api/v1/auth/refresh",
            "/api/v1/auth/me",
            "/api/v1/auth/logout"
    );

    @Autowired
    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider) {
        this.tokenProvider = tokenProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // Set up correlation ID for structured logging
        String correlationId = request.getHeader("X-Correlation-ID");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }
        MDC.put("correlationId", correlationId);
        response.setHeader("X-Correlation-ID", correlationId);

        String token = extractToken(request);

        if (token != null && tokenProvider.validateToken(token)
                && !tokenProvider.isMfaChallengeToken(token)
                && SecurityContextHolder.getContext().getAuthentication() == null) {

            // Restrict password-expired tokens to only change-password and refresh
            if (tokenProvider.isPasswordExpiredToken(token)) {
                String path = request.getRequestURI();
                if (!PASSWORD_EXPIRED_ALLOWED_PATHS.contains(path)) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json");
                    response.getWriter().write(
                            "{\"errors\":[{\"code\":\"PASSWORD_EXPIRED\",\"message\":\"Password change required\"}]}");
                    return;
                }
            }

            String username = tokenProvider.getUsername(token);
            Long userId = tokenProvider.getUserId(token);
            Long tenantId = tokenProvider.getTenantId(token);
            List<String> roles = tokenProvider.getRoles(token);
            List<Long> roleIds = tokenProvider.getRoleIds(token);

            List<SimpleGrantedAuthority> authorities = roles.stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                    .toList();

            PlatformAuthenticationToken authToken = new PlatformAuthenticationToken(
                    username, null, authorities, userId, tenantId, roleIds);

            SecurityContextHolder.getContext().setAuthentication(authToken);

            TenantContext.setTenantId(tenantId);
            TenantContext.setUserId(userId);

            // Enrich MDC with authenticated user context
            MDC.put("tenantId", String.valueOf(tenantId));
            MDC.put("userId", String.valueOf(userId));
        }

        try {
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            MDC.clear();
        }
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
