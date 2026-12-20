package com.chikitsaspace.authservice.service;

import com.chikitsaspace.authservice.enums.UserRole;
import java.util.List;
import java.util.Set;

public interface RoleService {
    List<UserRole> get(String userId);
    List<UserRole> assign(String userId, Set<UserRole> roles);
    List<UserRole> update(String userId, Set<UserRole> roles);
}
