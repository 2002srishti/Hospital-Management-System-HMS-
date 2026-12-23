package com.chikitsaspace.userservice.repository;

import com.chikitsaspace.userservice.entity.UserProfile;
import com.chikitsaspace.userservice.enums.UserType;
import java.util.UUID;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {
    boolean existsByEmailIgnoreCase(String email);
    List<UserProfile> findByUserTypeAndActiveTrue(UserType userType);
    List<UserProfile> findByDepartment_IdAndUserTypeAndActiveTrue(UUID departmentId, UserType userType);
    Page<UserProfile> findByActiveTrue(Pageable pageable);
    Page<UserProfile> findByUserTypeAndActiveTrue(UserType userType, Pageable pageable);
    Page<UserProfile> findByDepartment_IdAndActiveTrue(UUID departmentId, Pageable pageable);
    Page<UserProfile> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String firstName, String lastName, String email, Pageable pageable);
    java.util.Optional<UserProfile> findByKeycloakUserIdOrEmailIgnoreCase(String keycloakUserId, String email);
    java.util.Optional<UserProfile> findByKeycloakUserId(String keycloakUserId);

    @Query("select u from UserProfile u where u.active = true " +
            "and (:type is null or u.userType = :type) " +
            "and (:departmentId is null or u.department.id = :departmentId) " +
            "and (:query is null or lower(u.firstName) like lower(concat('%', :query, '%')) " +
            "or lower(u.lastName) like lower(concat('%', :query, '%')) " +
            "or lower(u.email) like lower(concat('%', :query, '%')))")
    Page<UserProfile> search(@Param("type") UserType type,
            @Param("departmentId") UUID departmentId,
            @Param("query") String query, Pageable pageable);

    @Query("select u from UserProfile u where u.userType in :types " +
            "and (:staffType is null or u.userType = :staffType) " +
            "and (:active is null or u.active = :active) " +
            "and (:departmentId is null or u.department.id = :departmentId) " +
            "and (:specialization is null or lower(coalesce(u.specialization, '')) " +
            "like lower(concat('%', :specialization, '%'))) " +
            "and (:query is null or lower(concat(u.firstName, ' ', u.lastName)) " +
            "like lower(concat('%', :query, '%')) or lower(u.email) like lower(concat('%', :query, '%')) " +
            "or lower(coalesce(u.specialization, '')) like lower(concat('%', :query, '%')))")
    Page<UserProfile> searchCareTeam(@Param("types") Set<UserType> types,
            @Param("staffType") UserType staffType, @Param("active") Boolean active,
            @Param("departmentId") UUID departmentId, @Param("specialization") String specialization,
            @Param("query") String query, Pageable pageable);
}
