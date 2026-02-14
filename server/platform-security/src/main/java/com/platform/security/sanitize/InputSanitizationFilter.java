package com.platform.security.sanitize;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
@Slf4j
public class InputSanitizationFilter extends OncePerRequestFilter {

    private static final Set<String> MUTATION_METHODS = Set.of("POST", "PUT", "PATCH");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String method = request.getMethod();
        String contentType = request.getContentType();

        // Skip non-mutation requests and multipart (file uploads)
        if (!MUTATION_METHODS.contains(method)
                || (contentType != null && contentType.toLowerCase().startsWith("multipart/"))) {
            chain.doFilter(request, response);
            return;
        }

        chain.doFilter(new SanitizedRequestWrapper(request), response);
    }
}
