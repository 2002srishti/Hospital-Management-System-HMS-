package com.chikitsaspace.authservice.repository;

import com.chikitsaspace.authservice.entity.UserRoleMapping;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleMappingRepository extends JpaRepository<UserRoleMapping, UUID> {
    List<UserRoleMapping> findByKeycloakUserId(String keycloakUserId);
    void deleteByKeycloakUserId(String keycloakUserId);
}
