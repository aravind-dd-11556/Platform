package com.platform.service.acl;

import com.platform.common.constants.StatusConstants;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.*;
import com.platform.model.entity.*;
import com.platform.repository.acl.*;
import com.platform.security.jwt.JwtTokenProvider;
import com.platform.service.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class UserInvitationService {

    private final UserInvitationRepository invitationRepository;
    private final AclUserRepository userRepository;
    private final AclRoleRepository roleRepository;
    private final AclUserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final SecurityPolicyService securityPolicyService;
    private final NotificationService notificationService;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_EXPIRY_DAYS = 7;

    public InvitationResponse invite(Long tenantId, Long invitedBy, InviteRequest request) {
        // Check if already invited and pending
        if (invitationRepository.existsByTenantIdAndEmailAndStatus(tenantId, request.getEmail(), "PENDING")) {
            throw new PlatformException("An invitation is already pending for this email",
                    HttpStatus.CONFLICT, "INVITATION_PENDING");
        }

        // Check if user already exists
        if (userRepository.findByEmailAndTenantIdAndStatusNot(request.getEmail(), tenantId, StatusConstants.DELETED).isPresent()) {
            throw new PlatformException("A user with this email already exists",
                    HttpStatus.CONFLICT, "USER_EXISTS");
        }

        String token = generateToken();

        UserInvitation invitation = UserInvitation.builder()
                .tenantId(tenantId)
                .email(request.getEmail())
                .inviteToken(token)
                .roleId(request.getRoleId())
                .invitedBy(invitedBy)
                .expiresAt(Instant.now().plus(TOKEN_EXPIRY_DAYS, ChronoUnit.DAYS))
                .status("PENDING")
                .build();

        invitation = invitationRepository.save(invitation);

        // Send invitation email (stub)
        notificationService.sendEmail(
                request.getEmail(),
                "You've been invited to the platform",
                "Use this token to accept your invitation: " + token
        );

        log.info("Invitation sent to {} by user {}", request.getEmail(), invitedBy);
        return mapToResponse(invitation);
    }

    public List<InvitationResponse> bulkInvite(Long tenantId, Long invitedBy, BulkInviteRequest request) {
        return request.getInvitations().stream()
                .map(inv -> {
                    try {
                        return invite(tenantId, invitedBy, inv);
                    } catch (PlatformException e) {
                        log.warn("Skipping invitation for {}: {}", inv.getEmail(), e.getMessage());
                        return null;
                    }
                })
                .filter(r -> r != null)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InvitationResponse> list(Long tenantId) {
        return invitationRepository.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    public void cancel(Long id, Long tenantId) {
        UserInvitation invitation = invitationRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new PlatformException("Invitation not found",
                        HttpStatus.NOT_FOUND, "INVITATION_NOT_FOUND"));

        if (!"PENDING".equals(invitation.getStatus())) {
            throw new PlatformException("Only pending invitations can be cancelled",
                    HttpStatus.BAD_REQUEST, "INVITATION_NOT_PENDING");
        }

        invitation.setStatus("CANCELLED");
        invitationRepository.save(invitation);
        log.info("Invitation {} cancelled", id);
    }

    @Transactional(readOnly = true)
    public InvitationResponse getByToken(String token) {
        UserInvitation invitation = invitationRepository.findByInviteToken(token)
                .orElseThrow(() -> new PlatformException("Invalid invitation token",
                        HttpStatus.NOT_FOUND, "INVALID_TOKEN"));
        return mapToResponse(invitation);
    }

    public AuthResponse acceptInvitation(String token, AcceptInvitationRequest request) {
        UserInvitation invitation = invitationRepository.findByInviteToken(token)
                .orElseThrow(() -> new PlatformException("Invalid invitation token",
                        HttpStatus.NOT_FOUND, "INVALID_TOKEN"));

        if (!"PENDING".equals(invitation.getStatus())) {
            throw new PlatformException("Invitation is no longer valid",
                    HttpStatus.BAD_REQUEST, "INVITATION_USED");
        }

        if (Instant.now().isAfter(invitation.getExpiresAt())) {
            invitation.setStatus("EXPIRED");
            invitationRepository.save(invitation);
            throw new PlatformException("Invitation has expired",
                    HttpStatus.BAD_REQUEST, "INVITATION_EXPIRED");
        }

        Long tenantId = invitation.getTenantId();

        // Check username availability
        if (userRepository.existsByUsernameAndTenantId(request.getUsername(), tenantId)) {
            throw new PlatformException("Username is already taken",
                    HttpStatus.CONFLICT, "USERNAME_TAKEN");
        }

        // Validate password against policy
        securityPolicyService.validatePassword(request.getPassword(), tenantId);

        // Create user
        AclUser user = AclUser.builder()
                .tenantId(tenantId)
                .username(request.getUsername())
                .email(invitation.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .passwordChangedAt(Instant.now())
                .status(StatusConstants.ACTIVE)
                .build();
        user = userRepository.save(user);

        // Save password history
        securityPolicyService.savePasswordHistory(tenantId, user.getId(), user.getPasswordHash());

        // Assign role
        Long roleId = invitation.getRoleId();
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

        // Mark invitation as accepted
        invitation.setStatus("ACCEPTED");
        invitation.setAcceptedAt(Instant.now());
        invitationRepository.save(invitation);

        // Reload user with roles
        user = userRepository.findByIdAndTenantIdAndStatusNot(user.getId(), tenantId, StatusConstants.DELETED)
                .orElse(user);

        // Generate JWT
        List<String> roleNames = user.getRoles().stream().map(AclRole::getRoleName).toList();
        List<Long> roleIds = user.getRoles().stream().map(AclRole::getId).toList();
        String jwt = tokenProvider.generateToken(user.getId(), user.getUsername(), tenantId, roleNames, roleIds);

        log.info("Invitation accepted: user {} created from invitation {}", user.getId(), invitation.getId());

        return AuthResponse.builder()
                .token(jwt)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getExpirationMs() / 1000)
                .build();
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private InvitationResponse mapToResponse(UserInvitation inv) {
        return InvitationResponse.builder()
                .id(inv.getId())
                .email(inv.getEmail())
                .roleId(inv.getRoleId())
                .status(inv.getStatus())
                .expiresAt(inv.getExpiresAt() != null ? inv.getExpiresAt().toString() : null)
                .acceptedAt(inv.getAcceptedAt() != null ? inv.getAcceptedAt().toString() : null)
                .createdAt(inv.getCreatedAt() != null ? inv.getCreatedAt().toString() : null)
                .invitedBy(inv.getInvitedBy())
                .build();
    }
}
