package com.platform.security.apikey;

import com.platform.common.context.TenantContext;
import com.platform.security.PlatformAuthenticationToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-API-Key";

    private final ApiKeyAuthenticator apiKeyAuthenticator;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String apiKey = request.getHeader(API_KEY_HEADER);

        if (apiKey != null && !apiKey.isBlank()
                && SecurityContextHolder.getContext().getAuthentication() == null) {

            ApiKeyAuthenticator.ApiKeyAuthResult result = apiKeyAuthenticator.authenticate(apiKey);

            if (result.authenticated()) {
                List<SimpleGrantedAuthority> authorities = result.roleNames().stream()
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                        .toList();

                PlatformAuthenticationToken authToken = new PlatformAuthenticationToken(
                        "api-key:" + apiKey.substring(0, Math.min(8, apiKey.length())),
                        null, authorities,
                        result.userId(), result.tenantId(), result.roleIds());

                SecurityContextHolder.getContext().setAuthentication(authToken);
                TenantContext.setTenantId(result.tenantId());
                TenantContext.setUserId(result.userId());
            } else {
                log.debug("API key authentication failed: {}", result.failureReason());
            }
        }

        chain.doFilter(request, response);
    }
}
