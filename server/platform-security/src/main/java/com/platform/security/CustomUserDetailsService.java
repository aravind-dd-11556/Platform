package com.platform.security;

import com.platform.common.constants.StatusConstants;
import com.platform.common.constants.TenantConstants;
import com.platform.model.entity.AclUser;
import com.platform.repository.acl.AclUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final AclUserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        // Try username first, then email
        AclUser user = userRepository
                .findByUsernameAndTenantIdAndStatusNot(username, tenantId, StatusConstants.DELETED)
                .or(() -> userRepository.findByEmailAndTenantIdAndStatusNot(username, tenantId, StatusConstants.DELETED))
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        return new PlatformUserDetails(user);
    }
}
