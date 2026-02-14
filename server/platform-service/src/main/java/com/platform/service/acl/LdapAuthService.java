package com.platform.service.acl;

import com.platform.common.constants.StatusConstants;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.*;
import com.platform.model.entity.*;
import com.platform.repository.acl.*;
import com.platform.security.jwt.JwtTokenProvider;
import com.unboundid.ldap.sdk.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class LdapAuthService {

    private final LdapConfigRepository ldapConfigRepository;
    private final AclUserRepository userRepository;
    private final AclRoleRepository roleRepository;
    private final AclUserRoleRepository userRoleRepository;
    private final JwtTokenProvider tokenProvider;

    @Transactional(readOnly = true)
    public LdapConfigResponse getConfig(Long tenantId) {
        return ldapConfigRepository.findByTenantId(tenantId)
                .map(this::mapToResponse)
                .orElse(LdapConfigResponse.builder().enabled(false).build());
    }

    public LdapConfigResponse saveConfig(Long tenantId, Long userId, LdapConfigRequest request) {
        LdapConfig config = ldapConfigRepository.findByTenantId(tenantId)
                .orElseGet(() -> LdapConfig.builder().tenantId(tenantId).createdBy(userId).build());

        config.setEnabled(request.isEnabled());
        config.setServerUrl(request.getServerUrl());
        config.setBaseDn(request.getBaseDn());
        config.setBindDn(request.getBindDn());
        if (request.getBindPassword() != null && !request.getBindPassword().isEmpty()) {
            config.setBindPassword(request.getBindPassword());
        }
        config.setUserSearchBase(request.getUserSearchBase());
        config.setUserSearchFilter(request.getUserSearchFilter());
        config.setEmailAttribute(request.getEmailAttribute());
        config.setFirstNameAttr(request.getFirstNameAttr());
        config.setLastNameAttr(request.getLastNameAttr());
        config.setGroupSearchBase(request.getGroupSearchBase());
        config.setGroupSearchFilter(request.getGroupSearchFilter());
        config.setAutoProvision(request.isAutoProvision());
        config.setDefaultRoleId(request.getDefaultRoleId());

        return mapToResponse(ldapConfigRepository.save(config));
    }

    public AuthResponse authenticate(Long tenantId, LdapLoginRequest request) {
        LdapConfig config = getEnabledConfig(tenantId);

        // 1. Connect to LDAP and authenticate user
        LdapUserInfo userInfo = ldapAuthenticate(config, request.getUsername(), request.getPassword());

        // 2. Find or create local user
        AclUser user = userRepository.findByEmailAndTenantIdAndStatusNot(userInfo.email, tenantId, StatusConstants.DELETED)
                .orElse(null);

        if (user == null) {
            if (!Boolean.TRUE.equals(config.getAutoProvision())) {
                throw new PlatformException("User not found and auto-provisioning is disabled",
                        HttpStatus.FORBIDDEN, "USER_NOT_PROVISIONED");
            }
            user = provisionUser(tenantId, userInfo, config);
        }

        // 3. Generate JWT
        List<String> roleNames = user.getRoles().stream().map(AclRole::getRoleName).toList();
        List<Long> roleIds = user.getRoles().stream().map(AclRole::getId).toList();
        String token = tokenProvider.generateToken(user.getId(), user.getUsername(), tenantId, roleNames, roleIds);

        log.info("LDAP login successful for user: id={}, email={}", user.getId(), userInfo.email);

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getExpirationMs() / 1000)
                .build();
    }

    public String testConnection(Long tenantId) {
        LdapConfig config = ldapConfigRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new PlatformException("LDAP not configured", HttpStatus.NOT_FOUND, "LDAP_NOT_CONFIGURED"));

        try {
            LDAPConnection conn = createConnection(config);
            conn.close();
            return "Connection successful";
        } catch (LDAPException e) {
            return "Connection failed: " + e.getMessage();
        }
    }

    public int syncUsers(Long tenantId) {
        LdapConfig config = getEnabledConfig(tenantId);
        int synced = 0;

        try {
            LDAPConnection conn = createConnection(config);
            String searchBase = config.getUserSearchBase() != null
                    ? config.getUserSearchBase() + "," + config.getBaseDn()
                    : config.getBaseDn();

            SearchResult result = conn.search(searchBase, SearchScope.SUB, "(objectClass=person)",
                    config.getEmailAttribute(), config.getFirstNameAttr(), config.getLastNameAttr());

            for (SearchResultEntry entry : result.getSearchEntries()) {
                String email = entry.getAttributeValue(config.getEmailAttribute());
                if (email == null) continue;

                boolean exists = userRepository.findByEmailAndTenantIdAndStatusNot(email, tenantId, StatusConstants.DELETED).isPresent();
                if (!exists) {
                    LdapUserInfo info = new LdapUserInfo(
                            email,
                            entry.getAttributeValue(config.getFirstNameAttr()),
                            entry.getAttributeValue(config.getLastNameAttr())
                    );
                    provisionUser(tenantId, info, config);
                    synced++;
                }
            }
            conn.close();
        } catch (LDAPException e) {
            log.error("LDAP sync failed: {}", e.getMessage());
            throw new PlatformException("LDAP sync failed: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR, "LDAP_SYNC_FAILED");
        }

        log.info("LDAP sync complete: {} users provisioned for tenant {}", synced, tenantId);
        return synced;
    }

    @Transactional(readOnly = true)
    public boolean isEnabled(Long tenantId) {
        return ldapConfigRepository.findByTenantId(tenantId)
                .map(LdapConfig::getEnabled)
                .orElse(false);
    }

    // Private helpers

    private LdapUserInfo ldapAuthenticate(LdapConfig config, String username, String password) {
        try {
            LDAPConnection conn = createConnection(config);

            // Search for user
            String searchBase = config.getUserSearchBase() != null
                    ? config.getUserSearchBase() + "," + config.getBaseDn()
                    : config.getBaseDn();

            String filter = config.getUserSearchFilter().replace("{0}", Filter.encodeValue(username));

            SearchResult result = conn.search(searchBase, SearchScope.SUB, filter,
                    config.getEmailAttribute(), config.getFirstNameAttr(), config.getLastNameAttr());

            if (result.getEntryCount() == 0) {
                conn.close();
                throw new PlatformException("Invalid LDAP credentials",
                        HttpStatus.UNAUTHORIZED, "LDAP_AUTH_FAILED");
            }

            SearchResultEntry entry = result.getSearchEntries().get(0);
            String userDn = entry.getDN();

            // Bind as user to verify password
            try {
                BindResult bindResult = conn.bind(userDn, password);
                if (bindResult.getResultCode() != ResultCode.SUCCESS) {
                    throw new PlatformException("Invalid LDAP credentials",
                            HttpStatus.UNAUTHORIZED, "LDAP_AUTH_FAILED");
                }
            } catch (LDAPException e) {
                conn.close();
                throw new PlatformException("Invalid LDAP credentials",
                        HttpStatus.UNAUTHORIZED, "LDAP_AUTH_FAILED");
            }

            String email = entry.getAttributeValue(config.getEmailAttribute());
            String firstName = entry.getAttributeValue(config.getFirstNameAttr());
            String lastName = entry.getAttributeValue(config.getLastNameAttr());
            conn.close();

            if (email == null) {
                throw new PlatformException("LDAP user has no email attribute",
                        HttpStatus.BAD_REQUEST, "LDAP_NO_EMAIL");
            }

            return new LdapUserInfo(email, firstName, lastName);
        } catch (PlatformException e) {
            throw e;
        } catch (LDAPException e) {
            log.error("LDAP authentication failed: {}", e.getMessage());
            throw new PlatformException("LDAP authentication failed",
                    HttpStatus.INTERNAL_SERVER_ERROR, "LDAP_ERROR");
        }
    }

    private LDAPConnection createConnection(LdapConfig config) throws LDAPException {
        String url = config.getServerUrl();
        String host;
        int port;
        if (url.contains("://")) {
            String stripped = url.substring(url.indexOf("://") + 3);
            String[] parts = stripped.split(":");
            host = parts[0];
            port = parts.length > 1 ? Integer.parseInt(parts[1].replaceAll("/.*", "")) : 389;
        } else {
            String[] parts = url.split(":");
            host = parts[0];
            port = parts.length > 1 ? Integer.parseInt(parts[1]) : 389;
        }

        LDAPConnection conn = new LDAPConnection(host, port);

        if (config.getBindDn() != null && config.getBindPassword() != null) {
            conn.bind(config.getBindDn(), config.getBindPassword());
        }

        return conn;
    }

    private AclUser provisionUser(Long tenantId, LdapUserInfo info, LdapConfig config) {
        String base = info.email.split("@")[0].replaceAll("[^a-zA-Z0-9_]", "");
        if (base.isEmpty()) base = "user";
        String username = base;
        int suffix = 1;
        while (userRepository.existsByUsernameAndTenantId(username, tenantId)) {
            username = base + suffix++;
        }

        AclUser user = AclUser.builder()
                .tenantId(tenantId)
                .username(username)
                .email(info.email)
                .firstName(info.firstName)
                .lastName(info.lastName)
                .status(StatusConstants.ACTIVE)
                .build();
        user = userRepository.save(user);

        Long roleId = config.getDefaultRoleId();
        AclRole role = null;
        if (roleId != null) {
            role = roleRepository.findById(roleId).orElse(null);
        }
        if (role == null) {
            role = roleRepository.findByRoleNameAndTenantIdAndStatusNot("USER", tenantId, StatusConstants.DELETED)
                    .orElse(null);
        }
        if (role != null) {
            AclUserRole entry = AclUserRole.builder()
                    .id(new AclUserRoleId(user.getId(), role.getId(), tenantId))
                    .build();
            userRoleRepository.save(entry);
        }

        user = userRepository.findByIdAndTenantIdAndStatusNot(user.getId(), tenantId, StatusConstants.DELETED)
                .orElse(user);

        log.info("Auto-provisioned LDAP user: id={}, email={}", user.getId(), info.email);
        return user;
    }

    private LdapConfig getEnabledConfig(Long tenantId) {
        return ldapConfigRepository.findByTenantId(tenantId)
                .filter(LdapConfig::getEnabled)
                .orElseThrow(() -> new PlatformException("LDAP is not enabled", HttpStatus.BAD_REQUEST, "LDAP_NOT_ENABLED"));
    }

    private LdapConfigResponse mapToResponse(LdapConfig config) {
        return LdapConfigResponse.builder()
                .id(config.getId())
                .enabled(config.getEnabled())
                .serverUrl(config.getServerUrl())
                .baseDn(config.getBaseDn())
                .bindDn(config.getBindDn())
                .hasBindPassword(config.getBindPassword() != null)
                .userSearchBase(config.getUserSearchBase())
                .userSearchFilter(config.getUserSearchFilter())
                .emailAttribute(config.getEmailAttribute())
                .firstNameAttr(config.getFirstNameAttr())
                .lastNameAttr(config.getLastNameAttr())
                .groupSearchBase(config.getGroupSearchBase())
                .groupSearchFilter(config.getGroupSearchFilter())
                .autoProvision(config.getAutoProvision())
                .defaultRoleId(config.getDefaultRoleId())
                .createdAt(config.getCreatedAt() != null ? config.getCreatedAt().toString() : null)
                .build();
    }

    private record LdapUserInfo(String email, String firstName, String lastName) {}
}
