package com.chikitsaspace.authservice.entity;

import com.chikitsaspace.authservice.enums.AccountStatus;
import com.chikitsaspace.authservice.enums.UserRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

@Entity
@Table(name = "user_role_mappings", uniqueConstraints =
        @UniqueConstraint(name = "uk_user_role_mapping", columnNames = {"keycloak_user_id", "user_role"}))
public class UserRoleMapping {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "keycloak_user_id", nullable = false, length = 64)
    private String keycloakUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole userRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatus accountStatus;

    public UserRoleMapping() { }
    public UserRoleMapping(String keycloakUserId, UserRole userRole, AccountStatus accountStatus) {
        this.keycloakUserId = keycloakUserId;
        this.userRole = userRole;
        this.accountStatus = accountStatus;
    }
    public UUID getId() { return id; }
    public String getKeycloakUserId() { return keycloakUserId; }
    public UserRole getUserRole() { return userRole; }
    public void setUserRole(UserRole userRole) { this.userRole = userRole; }
    public AccountStatus getAccountStatus() { return accountStatus; }
    public void setAccountStatus(AccountStatus accountStatus) { this.accountStatus = accountStatus; }
}
