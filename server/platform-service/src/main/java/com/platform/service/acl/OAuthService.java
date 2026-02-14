package com.platform.service.acl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.*;
import com.platform.model.entity.*;
import com.platform.repository.acl.*;
import com.platform.security.jwt.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class OAuthService {

    private final OAuthProviderConfigRepository providerConfigRepository;
    private final OAuthLinkedAccountRepository linkedAccountRepository;
    private final AclUserRepository userRepository;
    private final AclRoleRepository roleRepository;
    private final AclUserRoleRepository userRoleRepository;
    private final JwtTokenProvider tokenProvider;
    private final ObjectMapper objectMapper;

    @Value("${platform.security.jwt.secret}")
    private String jwtSecret;

    private final RestTemplate restTemplate = new RestTemplate();
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final Map<String, ProviderEndpoints> PROVIDER_ENDPOINTS = Map.of(
            "google", new ProviderEndpoints(
                    "https://accounts.google.com/o/oauth2/v2/auth",
                    "https://oauth2.googleapis.com/token",
                    "https://www.googleapis.com/oauth2/v3/userinfo",
                    "openid email profile"
            ),
            "github", new ProviderEndpoints(
                    "https://github.com/login/oauth/authorize",
                    "https://github.com/login/oauth/access_token",
                    "https://api.github.com/user",
                    "user:email"
            ),
            "microsoft", new ProviderEndpoints(
                    "https://login.microsoftonline.com/common/oauth2/v2/authorize",
                    "https://login.microsoftonline.com/common/oauth2/v2/token",
                    "https://graph.microsoft.com/v1.0/me",
                    "openid email profile"
            )
    );

    public String getAuthorizationUrl(String provider, String redirectUri, Long tenantId) {
        OAuthProviderConfig config = getEnabledProvider(tenantId, provider);
        ProviderEndpoints endpoints = getEndpoints(provider);

        String state = generateState(tenantId);
        String scopes = config.getScopes() != null ? config.getScopes() : endpoints.defaultScopes;

        return endpoints.authUrl +
                "?client_id=" + encodeUrl(config.getClientId()) +
                "&redirect_uri=" + encodeUrl(redirectUri) +
                "&response_type=code" +
                "&scope=" + encodeUrl(scopes) +
                "&state=" + state +
                "&access_type=offline";
    }

    public AuthResponse handleCallback(String provider, OAuthCallbackRequest request, Long tenantId) {
        validateState(request.getState(), tenantId);

        OAuthProviderConfig config = getEnabledProvider(tenantId, provider);
        ProviderEndpoints endpoints = getEndpoints(provider);

        String accessToken = exchangeCodeForToken(provider, config, endpoints, request.getCode(), request.getRedirectUri());
        OAuthUserInfo userInfo = fetchUserInfo(provider, accessToken, endpoints.userInfoUrl);

        return findOrCreateUser(tenantId, provider, userInfo, accessToken);
    }

    public void linkAccount(Long userId, Long tenantId, String provider, String code, String redirectUri) {
        OAuthProviderConfig config = getEnabledProvider(tenantId, provider);
        ProviderEndpoints endpoints = getEndpoints(provider);

        String accessToken = exchangeCodeForToken(provider, config, endpoints, code, redirectUri);
        OAuthUserInfo userInfo = fetchUserInfo(provider, accessToken, endpoints.userInfoUrl);

        linkedAccountRepository.findByUserIdAndProviderName(userId, provider)
                .ifPresent(existing -> {
                    throw new PlatformException("Account already linked to " + provider,
                            HttpStatus.CONFLICT, "ALREADY_LINKED");
                });

        linkedAccountRepository.findByTenantIdAndProviderNameAndProviderUserId(tenantId, provider, userInfo.id)
                .ifPresent(existing -> {
                    throw new PlatformException("This " + provider + " account is already linked to another user",
                            HttpStatus.CONFLICT, "PROVIDER_ACCOUNT_TAKEN");
                });

        OAuthLinkedAccount link = OAuthLinkedAccount.builder()
                .tenantId(tenantId)
                .userId(userId)
                .providerName(provider)
                .providerUserId(userInfo.id)
                .providerEmail(userInfo.email)
                .providerNameAttr(userInfo.name)
                .accessToken(accessToken)
                .build();
        linkedAccountRepository.save(link);

        log.info("Linked {} account for user: id={}", provider, userId);
    }

    public void unlinkAccount(Long userId, String provider) {
        OAuthLinkedAccount linked = linkedAccountRepository.findByUserIdAndProviderName(userId, provider)
                .orElseThrow(() -> new PlatformException("No linked account found for provider: " + provider,
                        HttpStatus.NOT_FOUND, "LINKED_ACCOUNT_NOT_FOUND"));

        AclUser user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));
        List<OAuthLinkedAccount> allLinks = linkedAccountRepository.findByUserId(userId);

        if (user.getPasswordHash() == null && allLinks.size() <= 1) {
            throw new PlatformException("Cannot unlink last login method. Set a password first.",
                    HttpStatus.BAD_REQUEST, "LAST_LOGIN_METHOD");
        }

        linkedAccountRepository.deleteByUserIdAndProviderName(userId, provider);
        log.info("Unlinked {} account for user: id={}", provider, userId);
    }

    @Transactional(readOnly = true)
    public List<OAuthLinkedAccountResponse> getLinkedAccounts(Long userId) {
        return linkedAccountRepository.findByUserId(userId).stream()
                .map(link -> OAuthLinkedAccountResponse.builder()
                        .id(link.getId())
                        .providerName(link.getProviderName())
                        .providerEmail(link.getProviderEmail())
                        .providerNameAttr(link.getProviderNameAttr())
                        .linkedAt(link.getLinkedAt() != null ? link.getLinkedAt().toString() : null)
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OAuthProviderConfigResponse> listProviders(Long tenantId) {
        return providerConfigRepository.findByTenantId(tenantId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> listEnabledProviderNames(Long tenantId) {
        return providerConfigRepository.findByTenantIdAndEnabledTrue(tenantId).stream()
                .map(OAuthProviderConfig::getProviderName)
                .toList();
    }

    public OAuthProviderConfigResponse createProvider(Long tenantId, Long userId, OAuthProviderConfigRequest request) {
        providerConfigRepository.findByTenantIdAndProviderName(tenantId, request.getProviderName().toLowerCase())
                .ifPresent(existing -> {
                    throw new PlatformException("Provider already configured: " + request.getProviderName(),
                            HttpStatus.CONFLICT, "PROVIDER_EXISTS");
                });

        OAuthProviderConfig config = OAuthProviderConfig.builder()
                .tenantId(tenantId)
                .providerName(request.getProviderName().toLowerCase())
                .clientId(request.getClientId())
                .clientSecret(request.getClientSecret())
                .enabled(request.isEnabled())
                .scopes(request.getScopes())
                .extraConfig(request.getExtraConfig())
                .createdBy(userId)
                .build();

        return mapToResponse(providerConfigRepository.save(config));
    }

    public OAuthProviderConfigResponse updateProvider(Long id, Long tenantId, OAuthProviderConfigRequest request) {
        OAuthProviderConfig config = providerConfigRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("OAuth provider", id));

        config.setClientId(request.getClientId());
        config.setClientSecret(request.getClientSecret());
        config.setEnabled(request.isEnabled());
        config.setScopes(request.getScopes());
        config.setExtraConfig(request.getExtraConfig());

        return mapToResponse(providerConfigRepository.save(config));
    }

    public void deleteProvider(Long id, Long tenantId) {
        OAuthProviderConfig config = providerConfigRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("OAuth provider", id));
        providerConfigRepository.delete(config);
    }

    // Private helpers

    private AuthResponse findOrCreateUser(Long tenantId, String provider, OAuthUserInfo userInfo, String accessToken) {
        Optional<OAuthLinkedAccount> existingLink = linkedAccountRepository
                .findByTenantIdAndProviderNameAndProviderUserId(tenantId, provider, userInfo.id);

        AclUser user;
        if (existingLink.isPresent()) {
            OAuthLinkedAccount link = existingLink.get();
            link.setAccessToken(accessToken);
            linkedAccountRepository.save(link);

            user = userRepository.findByIdAndTenantIdAndStatusNot(link.getUserId(), tenantId, StatusConstants.DELETED)
                    .orElseThrow(() -> new PlatformException("Linked user not found",
                            HttpStatus.INTERNAL_SERVER_ERROR, "USER_NOT_FOUND"));
        } else {
            Optional<AclUser> existingUser = userRepository
                    .findByEmailAndTenantIdAndStatusNot(userInfo.email, tenantId, StatusConstants.DELETED);

            if (existingUser.isPresent()) {
                user = existingUser.get();
            } else {
                String username = generateUsername(userInfo.email, tenantId);
                user = AclUser.builder()
                        .tenantId(tenantId)
                        .username(username)
                        .email(userInfo.email)
                        .firstName(userInfo.name)
                        .status(StatusConstants.ACTIVE)
                        .build();
                user = userRepository.save(user);

                AclRole userRole = roleRepository
                        .findByRoleNameAndTenantIdAndStatusNot("USER", tenantId, StatusConstants.DELETED)
                        .orElse(null);
                if (userRole != null) {
                    AclUserRole entry = AclUserRole.builder()
                            .id(new AclUserRoleId(user.getId(), userRole.getId(), tenantId))
                            .build();
                    userRoleRepository.save(entry);
                }

                user = userRepository.findByIdAndTenantIdAndStatusNot(user.getId(), tenantId, StatusConstants.DELETED)
                        .orElse(user);

                log.info("Auto-provisioned OAuth user: id={}, email={}, provider={}", user.getId(), userInfo.email, provider);
            }

            OAuthLinkedAccount link = OAuthLinkedAccount.builder()
                    .tenantId(tenantId)
                    .userId(user.getId())
                    .providerName(provider)
                    .providerUserId(userInfo.id)
                    .providerEmail(userInfo.email)
                    .providerNameAttr(userInfo.name)
                    .accessToken(accessToken)
                    .build();
            linkedAccountRepository.save(link);
        }

        List<String> roleNames = user.getRoles().stream().map(AclRole::getRoleName).toList();
        List<Long> roleIds = user.getRoles().stream().map(AclRole::getId).toList();
        String token = tokenProvider.generateToken(user.getId(), user.getUsername(), tenantId, roleNames, roleIds);

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getExpirationMs() / 1000)
                .user(mapToUserResponse(user))
                .build();
    }

    private String exchangeCodeForToken(String provider, OAuthProviderConfig config,
                                        ProviderEndpoints endpoints, String code, String redirectUri) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            if ("github".equals(provider)) {
                headers.setAccept(List.of(MediaType.APPLICATION_JSON));
            }

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("grant_type", "authorization_code");
            body.add("code", code);
            body.add("redirect_uri", redirectUri);
            body.add("client_id", config.getClientId());
            body.add("client_secret", config.getClientSecret());

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    endpoints.tokenUrl, HttpMethod.POST, request, String.class);

            JsonNode json = objectMapper.readTree(response.getBody());
            String accessToken = json.has("access_token") ? json.get("access_token").asText() : null;
            if (accessToken == null) {
                throw new PlatformException("Failed to obtain access token from " + provider,
                        HttpStatus.BAD_REQUEST, "OAUTH_TOKEN_FAILED");
            }
            return accessToken;
        } catch (PlatformException e) {
            throw e;
        } catch (Exception e) {
            log.error("OAuth token exchange failed for {}: {}", provider, e.getMessage());
            throw new PlatformException("OAuth token exchange failed",
                    HttpStatus.BAD_REQUEST, "OAUTH_TOKEN_FAILED");
        }
    }

    private OAuthUserInfo fetchUserInfo(String provider, String accessToken, String userInfoUrl) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            if ("github".equals(provider)) {
                headers.setAccept(List.of(MediaType.APPLICATION_JSON));
            }

            HttpEntity<Void> request = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    userInfoUrl, HttpMethod.GET, request, String.class);

            JsonNode json = objectMapper.readTree(response.getBody());

            String id, email, name;
            switch (provider) {
                case "google" -> {
                    id = json.get("sub").asText();
                    email = json.has("email") ? json.get("email").asText() : null;
                    name = json.has("name") ? json.get("name").asText() : null;
                }
                case "github" -> {
                    id = String.valueOf(json.get("id").asInt());
                    email = json.has("email") && !json.get("email").isNull() ? json.get("email").asText() : null;
                    name = json.has("name") && !json.get("name").isNull() ? json.get("name").asText() : null;
                    if (email == null) {
                        email = fetchGitHubEmail(accessToken);
                    }
                }
                case "microsoft" -> {
                    id = json.get("id").asText();
                    email = json.has("mail") && !json.get("mail").isNull() ? json.get("mail").asText() :
                            json.has("userPrincipalName") ? json.get("userPrincipalName").asText() : null;
                    name = json.has("displayName") ? json.get("displayName").asText() : null;
                }
                default -> throw new PlatformException("Unsupported provider: " + provider,
                        HttpStatus.BAD_REQUEST, "UNSUPPORTED_PROVIDER");
            }

            if (email == null) {
                throw new PlatformException("Could not retrieve email from " + provider,
                        HttpStatus.BAD_REQUEST, "EMAIL_NOT_AVAILABLE");
            }

            return new OAuthUserInfo(id, email, name);
        } catch (PlatformException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to fetch user info from {}: {}", provider, e.getMessage());
            throw new PlatformException("Failed to fetch user info from " + provider,
                    HttpStatus.BAD_REQUEST, "OAUTH_USERINFO_FAILED");
        }
    }

    private String fetchGitHubEmail(String accessToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));
            HttpEntity<Void> request = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    "https://api.github.com/user/emails", HttpMethod.GET, request, String.class);

            JsonNode emails = objectMapper.readTree(response.getBody());
            for (JsonNode emailNode : emails) {
                if (emailNode.has("primary") && emailNode.get("primary").asBoolean()) {
                    return emailNode.get("email").asText();
                }
            }
            if (emails.isArray() && !emails.isEmpty()) {
                return emails.get(0).get("email").asText();
            }
        } catch (Exception e) {
            log.warn("Failed to fetch GitHub emails: {}", e.getMessage());
        }
        return null;
    }

    private String generateState(Long tenantId) {
        byte[] nonceBytes = new byte[16];
        SECURE_RANDOM.nextBytes(nonceBytes);
        String nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(nonceBytes);
        String data = tenantId + ":" + nonce;
        String hmac = hmacSha256(data);
        return Base64.getUrlEncoder().withoutPadding().encodeToString((data + ":" + hmac).getBytes(StandardCharsets.UTF_8));
    }

    private void validateState(String state, Long tenantId) {
        if (state == null || state.isEmpty()) {
            throw new PlatformException("Missing state parameter", HttpStatus.BAD_REQUEST, "INVALID_STATE");
        }
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(state), StandardCharsets.UTF_8);
            String[] parts = decoded.split(":", 3);
            if (parts.length != 3) throw new IllegalArgumentException("Invalid state format");

            Long stateTenantId = Long.parseLong(parts[0]);
            String nonce = parts[1];
            String hmac = parts[2];

            if (!stateTenantId.equals(tenantId)) {
                throw new IllegalArgumentException("Tenant mismatch");
            }

            String expectedHmac = hmacSha256(stateTenantId + ":" + nonce);
            if (!hmac.equals(expectedHmac)) {
                throw new IllegalArgumentException("HMAC mismatch");
            }
        } catch (PlatformException e) {
            throw e;
        } catch (Exception e) {
            throw new PlatformException("Invalid OAuth state", HttpStatus.BAD_REQUEST, "INVALID_STATE");
        }
    }

    private String hmacSha256(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("HMAC-SHA256 error", e);
        }
    }

    private String generateUsername(String email, Long tenantId) {
        String base = email.split("@")[0].replaceAll("[^a-zA-Z0-9_]", "");
        if (base.isEmpty()) base = "user";
        String username = base;
        int suffix = 1;
        while (userRepository.existsByUsernameAndTenantId(username, tenantId)) {
            username = base + suffix++;
        }
        return username;
    }

    private String encodeUrl(String value) {
        try {
            return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return value;
        }
    }

    private OAuthProviderConfig getEnabledProvider(Long tenantId, String provider) {
        return providerConfigRepository.findByTenantIdAndProviderName(tenantId, provider.toLowerCase())
                .filter(OAuthProviderConfig::getEnabled)
                .orElseThrow(() -> new PlatformException("OAuth provider not configured or disabled: " + provider,
                        HttpStatus.BAD_REQUEST, "PROVIDER_NOT_CONFIGURED"));
    }

    private ProviderEndpoints getEndpoints(String provider) {
        ProviderEndpoints endpoints = PROVIDER_ENDPOINTS.get(provider.toLowerCase());
        if (endpoints == null) {
            throw new PlatformException("Unsupported OAuth provider: " + provider,
                    HttpStatus.BAD_REQUEST, "UNSUPPORTED_PROVIDER");
        }
        return endpoints;
    }

    private OAuthProviderConfigResponse mapToResponse(OAuthProviderConfig config) {
        return OAuthProviderConfigResponse.builder()
                .id(config.getId())
                .providerName(config.getProviderName())
                .clientId(config.getClientId())
                .enabled(config.getEnabled())
                .scopes(config.getScopes())
                .extraConfig(config.getExtraConfig())
                .createdAt(config.getCreatedAt() != null ? config.getCreatedAt().toString() : null)
                .build();
    }

    private UserResponse mapToUserResponse(AclUser user) {
        List<RoleResponse> roles = user.getRoles().stream()
                .map(role -> RoleResponse.builder()
                        .id(role.getId())
                        .roleName(role.getRoleName())
                        .description(role.getDescription())
                        .isSystemRole(role.getIsSystemRole())
                        .status(role.getStatus())
                        .build())
                .toList();

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .locale(user.getLocale())
                .timezone(user.getTimezone())
                .lastLoginAt(user.getLastLoginAt() != null ? user.getLastLoginAt().toString() : null)
                .status(user.getStatus())
                .createdAt(user.getCreatedAt() != null ? user.getCreatedAt().toString() : null)
                .roles(roles)
                .build();
    }

    private record OAuthUserInfo(String id, String email, String name) {}
    private record ProviderEndpoints(String authUrl, String tokenUrl, String userInfoUrl, String defaultScopes) {}
}
