package com.platform.security.ip;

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
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class IpAccessControlFilter extends OncePerRequestFilter {

    private final IpAccessControlProvider ipAccessControlProvider;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (!(auth instanceof PlatformAuthenticationToken pat)) {
            chain.doFilter(request, response);
            return;
        }

        Long tenantId = pat.getTenantId();
        if (tenantId == null) {
            chain.doFilter(request, response);
            return;
        }

        try {
            String clientIp = getClientIp(request);
            List<String> whitelist = ipAccessControlProvider.getIpWhitelist(tenantId);
            List<String> blacklist = ipAccessControlProvider.getIpBlacklist(tenantId);

            // Whitelist check: if non-empty, client must be in whitelist
            if (whitelist != null && !whitelist.isEmpty()) {
                if (!isIpInList(clientIp, whitelist)) {
                    log.warn("IP {} blocked by whitelist for tenant {}", clientIp, tenantId);
                    writeBlockedResponse(response, clientIp);
                    return;
                }
            }

            // Blacklist check: if non-empty, client must NOT be in blacklist
            if (blacklist != null && !blacklist.isEmpty()) {
                if (isIpInList(clientIp, blacklist)) {
                    log.warn("IP {} blocked by blacklist for tenant {}", clientIp, tenantId);
                    writeBlockedResponse(response, clientIp);
                    return;
                }
            }
        } catch (Exception e) {
            // Fail-open: log and allow request on IP check errors
            log.warn("IP access control check failed (allowing request): {}", e.getMessage());
        }

        chain.doFilter(request, response);
    }

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private boolean isIpInList(String clientIp, List<String> ipList) {
        for (String entry : ipList) {
            try {
                if (entry.contains("/")) {
                    if (isInCidr(clientIp, entry)) return true;
                } else {
                    if (clientIp.equals(entry.trim())) return true;
                }
            } catch (Exception e) {
                log.debug("Failed to parse IP entry '{}': {}", entry, e.getMessage());
            }
        }
        return false;
    }

    private boolean isInCidr(String ip, String cidr) throws Exception {
        String[] parts = cidr.split("/");
        InetAddress network = InetAddress.getByName(parts[0].trim());
        int prefixLen = Integer.parseInt(parts[1].trim());
        InetAddress address = InetAddress.getByName(ip);

        byte[] networkBytes = network.getAddress();
        byte[] addressBytes = address.getAddress();
        if (networkBytes.length != addressBytes.length) return false;

        int fullBytes = prefixLen / 8;
        int remainingBits = prefixLen % 8;

        for (int i = 0; i < fullBytes; i++) {
            if (networkBytes[i] != addressBytes[i]) return false;
        }
        if (remainingBits > 0 && fullBytes < networkBytes.length) {
            int mask = (0xFF << (8 - remainingBits)) & 0xFF;
            if ((networkBytes[fullBytes] & mask) != (addressBytes[fullBytes] & mask)) return false;
        }
        return true;
    }

    private void writeBlockedResponse(HttpServletResponse response, String clientIp) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        ApiResponse<Void> body = ApiResponse.error("IP_BLOCKED",
                "Access denied. Your IP address (" + clientIp + ") is not allowed.");
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
