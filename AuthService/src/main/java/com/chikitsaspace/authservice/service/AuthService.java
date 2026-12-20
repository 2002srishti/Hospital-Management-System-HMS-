package com.chikitsaspace.authservice.service;

import com.chikitsaspace.authservice.dto.request.UserRegistrationRequest;
import com.chikitsaspace.authservice.dto.request.InternalUserRegistrationRequest;
import com.chikitsaspace.authservice.dto.response.UserDetailsResponse;
import com.chikitsaspace.authservice.dto.response.UserRegistrationResponse;
import com.chikitsaspace.authservice.enums.AccountStatus;
import com.chikitsaspace.authservice.enums.UserRole;
import java.util.List;
import java.util.Set;
import org.springframework.security.oauth2.jwt.Jwt;

public interface AuthService {
    UserRegistrationResponse register(Jwt jwt, UserRegistrationRequest request);
    UserRegistrationResponse createInternalUser(Jwt caller, InternalUserRegistrationRequest request);
    void resendInvitation(String userId);
    java.util.Map<String, Object> getCurrentUser(String accessToken);
    UserDetailsResponse getUser(String userId);
    List<UserRole> getRoles(String userId);
    List<UserRole> setRoles(String userId, Set<UserRole> roles);
    AccountStatus setEnabled(String userId, boolean enabled);
    java.util.Map<String, Object> refresh(String refreshToken);
    void revoke(String refreshToken);
}
