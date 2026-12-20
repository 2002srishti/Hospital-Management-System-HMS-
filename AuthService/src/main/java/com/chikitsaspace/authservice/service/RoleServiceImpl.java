package com.chikitsaspace.authservice.service;

import com.chikitsaspace.authservice.enums.UserRole;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class RoleServiceImpl implements RoleService {
    private final AuthService authService;
    public RoleServiceImpl(AuthService authService) { this.authService = authService; }
    @Override public List<UserRole> get(String userId) { return authService.getRoles(userId); }
    @Override public List<UserRole> assign(String userId, Set<UserRole> roles) { return authService.setRoles(userId, roles); }
    @Override public List<UserRole> update(String userId, Set<UserRole> roles) { return authService.setRoles(userId, roles); }
}
