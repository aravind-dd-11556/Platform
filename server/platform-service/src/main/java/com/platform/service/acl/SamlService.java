package com.platform.service.acl;

import com.platform.common.constants.StatusConstants;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.*;
import com.platform.model.entity.*;
import com.platform.repository.acl.*;
import com.platform.security.jwt.JwtTokenProvider;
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
public class SamlService {

    private final SamlConfigRepository samlConfigRepository;
    private final AclUserRepository userRepository;
    private final AclRoleRepository roleRepository;
    private final AclUserRoleRepository userRoleRepository;
    private final JwtTokenProvider tokenProvider;

    @Transactional(readOnly = true)
    public SamlConfigResponse getConfig(Long tenantId) {
        return samlConfigRepository.findByTenantId(tenantId)
                .map(this::mapToResponse)
                .orElse(SamlConfigResponse.builder().enabled(false).build());
    }

    public SamlConfigResponse saveConfig(Long tenantId, Long userId, SamlConfigRequest request) {
        SamlConfig config = samlConfigRepository.findByTenantId(tenantId)
                .orElseGet(() -> SamlConfig.builder().tenantId(tenantId).createdBy(userId).build());

        config.setEnabled(request.isEnabled());
        config.setEntityId(request.getEntityId());
        config.setIdpEntityId(request.getIdpEntityId());
        config.setIdpSsoUrl(request.getIdpSsoUrl());
        if (request.getIdpCertificate() != null) {
            config.setIdpCertificate(request.getIdpCertificate());
        }
        if (request.getSpPrivateKey() != null) {
            config.setSpPrivateKey(request.getSpPrivateKey());
        }
        if (request.getSpCertificate() != null) {
            config.setSpCertificate(request.getSpCertificate());
        }
        config.setNameIdFormat(request.getNameIdFormat());
        config.setAttributeMapping(request.getAttributeMapping());
        config.setAutoProvisionUsers(request.isAutoProvisionUsers());
        config.setDefaultRoleId(request.getDefaultRoleId());

        return mapToResponse(samlConfigRepository.save(config));
    }

    public String getSamlLoginUrl(Long tenantId) {
        SamlConfig config = getEnabledConfig(tenantId);
        if (config.getIdpSsoUrl() == null) {
            throw new PlatformException("IdP SSO URL not configured", HttpStatus.BAD_REQUEST, "IDP_NOT_CONFIGURED");
        }
        return config.getIdpSsoUrl();
    }

    public String generateSpMetadata(Long tenantId) {
        SamlConfig config = samlConfigRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new PlatformException("SAML not configured", HttpStatus.NOT_FOUND, "SAML_NOT_CONFIGURED"));

        // Generate basic SP metadata XML
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
                "<md:EntityDescriptor xmlns:md=\"urn:oasis:names:tc:SAML:2.0:metadata\" entityID=\"" + config.getEntityId() + "\">\n" +
                "  <md:SPSSODescriptor protocolSupportEnumeration=\"urn:oasis:names:tc:SAML:2.0:protocol\">\n" +
                "    <md:NameIDFormat>" + config.getNameIdFormat() + "</md:NameIDFormat>\n" +
                "    <md:AssertionConsumerService Binding=\"urn:oasis:names:tc:SAML:2.0:bindings:HTTP-POST\"\n" +
                "      Location=\"" + config.getEntityId() + "/api/v1/auth/saml/acs\" index=\"0\"/>\n" +
                "  </md:SPSSODescriptor>\n" +
                "</md:EntityDescriptor>";
    }

    public AuthResponse handleAcsResponse(Long tenantId, String samlResponse) {
        SamlConfig config = getEnabledConfig(tenantId);

        // In a production deployment, this would use the onelogin java-saml library
        // to properly validate the SAML Response XML, check signatures, etc.
        // For now, we provide a stub implementation that can be enhanced.
        String email = parseSamlResponseEmail(samlResponse, config);
        if (email == null) {
            throw new PlatformException("Could not extract email from SAML response",
                    HttpStatus.BAD_REQUEST, "SAML_PARSE_ERROR");
        }

        AclUser user = userRepository.findByEmailAndTenantIdAndStatusNot(email, tenantId, StatusConstants.DELETED)
                .orElse(null);

        if (user == null) {
            if (!Boolean.TRUE.equals(config.getAutoProvisionUsers())) {
                throw new PlatformException("User not found and auto-provisioning is disabled",
                        HttpStatus.FORBIDDEN, "USER_NOT_PROVISIONED");
            }
            user = provisionUser(tenantId, email, config);
        }

        List<String> roleNames = user.getRoles().stream().map(AclRole::getRoleName).toList();
        List<Long> roleIds = user.getRoles().stream().map(AclRole::getId).toList();
        String token = tokenProvider.generateToken(user.getId(), user.getUsername(), tenantId, roleNames, roleIds);

        log.info("SAML login successful for user: id={}, email={}", user.getId(), email);

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getExpirationMs() / 1000)
                .build();
    }

    @Transactional(readOnly = true)
    public boolean isEnabled(Long tenantId) {
        return samlConfigRepository.findByTenantId(tenantId)
                .map(SamlConfig::getEnabled)
                .orElse(false);
    }

    // Private helpers

    private String parseSamlResponseEmail(String samlResponse, SamlConfig config) {
        // Stub: In production, decode Base64 SAML Response, parse XML,
        // validate signature against idpCertificate, extract NameID or attribute
        // For now, this is a placeholder that would be replaced with actual SAML processing
        try {
            String decoded = new String(java.util.Base64.getDecoder().decode(samlResponse));
            // Extract email from NameID — simplified parsing
            int nameIdStart = decoded.indexOf("<saml:NameID");
            if (nameIdStart < 0) nameIdStart = decoded.indexOf("<NameID");
            if (nameIdStart >= 0) {
                int valueStart = decoded.indexOf(">", nameIdStart) + 1;
                int valueEnd = decoded.indexOf("<", valueStart);
                if (valueStart > 0 && valueEnd > valueStart) {
                    return decoded.substring(valueStart, valueEnd).trim();
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse SAML response: {}", e.getMessage());
        }
        return null;
    }

    private AclUser provisionUser(Long tenantId, String email, SamlConfig config) {
        String username = email.split("@")[0].replaceAll("[^a-zA-Z0-9_]", "");
        if (username.isEmpty()) username = "user";
        int suffix = 1;
        String base = username;
        while (userRepository.existsByUsernameAndTenantId(username, tenantId)) {
            username = base + suffix++;
        }

        AclUser user = AclUser.builder()
                .tenantId(tenantId)
                .username(username)
                .email(email)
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

        log.info("Auto-provisioned SAML user: id={}, email={}", user.getId(), email);
        return user;
    }

    private SamlConfig getEnabledConfig(Long tenantId) {
        return samlConfigRepository.findByTenantId(tenantId)
                .filter(SamlConfig::getEnabled)
                .orElseThrow(() -> new PlatformException("SAML is not enabled", HttpStatus.BAD_REQUEST, "SAML_NOT_ENABLED"));
    }

    private SamlConfigResponse mapToResponse(SamlConfig config) {
        return SamlConfigResponse.builder()
                .id(config.getId())
                .enabled(config.getEnabled())
                .entityId(config.getEntityId())
                .idpEntityId(config.getIdpEntityId())
                .idpSsoUrl(config.getIdpSsoUrl())
                .hasIdpCertificate(config.getIdpCertificate() != null)
                .nameIdFormat(config.getNameIdFormat())
                .attributeMapping(config.getAttributeMapping())
                .autoProvisionUsers(config.getAutoProvisionUsers())
                .defaultRoleId(config.getDefaultRoleId())
                .createdAt(config.getCreatedAt() != null ? config.getCreatedAt().toString() : null)
                .build();
    }
}
