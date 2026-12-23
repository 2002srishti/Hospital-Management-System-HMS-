package com.chikitsaspace.userservice.service;

import com.chikitsaspace.userservice.dto.request.UserProfileRequest;
import com.chikitsaspace.userservice.dto.request.UserProfileUpdateRequest;
import com.chikitsaspace.userservice.dto.request.CareTeamMemberRequest;
import com.chikitsaspace.userservice.dto.request.CareTeamMemberUpdateRequest;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.entity.Address;
import com.chikitsaspace.userservice.entity.Department;
import com.chikitsaspace.userservice.entity.UserProfile;
import com.chikitsaspace.userservice.enums.UserType;
import com.chikitsaspace.userservice.exception.DepartmentNotFoundException;
import com.chikitsaspace.userservice.exception.UserNotFoundException;
import com.chikitsaspace.userservice.mapper.UserProfileMapper;
import com.chikitsaspace.userservice.repository.DepartmentRepository;
import com.chikitsaspace.userservice.repository.UserProfileRepository;
import java.util.List;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileServiceImpl implements UserProfileService {
    private static final Set<UserType> CARE_TEAM_TYPES = EnumSet.of(
            UserType.DOCTOR, UserType.NURSE, UserType.PHARMACIST, UserType.LAB_TECHNICIAN);
    private final UserProfileRepository profiles;
    private final DepartmentRepository departments;
    private final UserProfileMapper mapper;

    public UserProfileServiceImpl(UserProfileRepository profiles, DepartmentRepository departments,
                                  UserProfileMapper mapper) {
        this.profiles = profiles;
        this.departments = departments;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public UserProfileResponse create(UserProfileRequest request) {
        if (profiles.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException("A user with this email already exists");
        }
        Department department = request.departmentId() == null ? null : departments.findById(request.departmentId())
                .orElseThrow(() -> new DepartmentNotFoundException(request.departmentId()));
        return mapper.toResponse(profiles.save(mapper.toEntity(request, department)));
    }

    @Override
    @Transactional
    public UserProfileResponse provision(UserProfileRequest request) {
        if (request.keycloakUserId() != null && !request.keycloakUserId().isBlank()) {
            var existing = profiles.findByKeycloakUserId(request.keycloakUserId());
            if (existing.isPresent()) {
                UserProfile profile = existing.get();
                if (!profile.getEmail().equalsIgnoreCase(request.email()) || profile.getUserType() != request.userType())
                    throw new org.springframework.web.server.ResponseStatusException(
                            org.springframework.http.HttpStatus.CONFLICT,
                            "Existing profile does not match the provisioned identity");
                return mapper.toResponse(profile);
            }
        }
        return create(request);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse get(UUID id) {
        return mapper.toResponse(profiles.findById(id).orElseThrow(() -> new UserNotFoundException(id)));
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getCurrent(String subject, String email) {
        UserProfile profile = profiles.findByKeycloakUserIdOrEmailIgnoreCase(subject, email)
                .orElseThrow(() -> new UserNotFoundException(subject));
        return mapper.toResponse(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserProfileResponse> search(UserType type, UUID departmentId, String query, Pageable pageable) {
        return profiles.search(type, departmentId, query == null || query.isBlank() ? null : query.trim(), pageable)
                .map(mapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserProfileResponse> searchCareTeam(UserType staffType, Boolean active, UUID departmentId,
            String specialization, String query, Pageable pageable) {
        validateCareTeamType(staffType);
        return profiles.searchCareTeam(CARE_TEAM_TYPES, staffType, active, departmentId,
                clean(specialization), clean(query), pageable).map(mapper::toResponse);
    }

    @Override
    @Transactional
    public UserProfileResponse createCareTeamMember(CareTeamMemberRequest request) {
        validateCareTeamType(request.userType());
        if (profiles.existsByEmailIgnoreCase(request.email())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "A user with this email already exists");
        }
        UserProfile profile = new UserProfile();
        profile.setFirstName(request.firstName().trim());
        profile.setLastName(request.lastName().trim());
        profile.setEmail(request.email().trim().toLowerCase(java.util.Locale.ROOT));
        profile.setPhone(request.phone());
        profile.setUserType(request.userType());
        profile.setDepartment(requireActiveDepartment(request.departmentId()));
        profile.setSpecialization(clean(request.specialization()));
        profile.setExperienceYears(request.experienceYears());
        profile.setConsultationFee(request.consultationFee());
        return mapper.toResponse(profiles.save(profile));
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getCareTeamMember(UUID id) {
        return mapper.toResponse(requireCareTeamMember(id));
    }

    @Override
    @Transactional
    public UserProfileResponse updateCareTeamMember(UUID id, CareTeamMemberUpdateRequest request) {
        UserProfile profile = requireCareTeamMember(id);
        profile.setFirstName(request.firstName().trim());
        profile.setLastName(request.lastName().trim());
        profile.setPhone(request.phone());
        profile.setDepartment(requireActiveDepartment(request.departmentId()));
        profile.setSpecialization(clean(request.specialization()));
        profile.setExperienceYears(request.experienceYears());
        profile.setConsultationFee(request.consultationFee());
        return mapper.toResponse(profiles.save(profile));
    }

    @Override
    @Transactional
    public UserProfileResponse setCareTeamMemberStatus(UUID id, boolean active) {
        UserProfile profile = requireCareTeamMember(id);
        profile.setActive(active);
        return mapper.toResponse(profiles.save(profile));
    }

    @Override
    @Transactional
    public UserProfileResponse update(UUID id, UserProfileUpdateRequest request) {
        UserProfile profile = profiles.findById(id).orElseThrow(() -> new UserNotFoundException(id));
        if (request.firstName() != null) profile.setFirstName(request.firstName().trim());
        if (request.lastName() != null) profile.setLastName(request.lastName().trim());
        if (request.phone() != null) profile.setPhone(request.phone());
        if (request.departmentId() != null) profile.setDepartment(departments.findById(request.departmentId())
                .orElseThrow(() -> new DepartmentNotFoundException(request.departmentId())));
        if (hasAddress(request)) {
            Address address = profile.getAddress() == null ? new Address() : profile.getAddress();
            if (request.addressLine1() != null) address.setLine1(request.addressLine1());
            if (request.addressLine2() != null) address.setLine2(request.addressLine2());
            if (request.city() != null) address.setCity(request.city());
            if (request.state() != null) address.setState(request.state());
            if (request.postalCode() != null) address.setPostalCode(request.postalCode());
            if (request.country() != null) address.setCountry(request.country());
            profile.setAddress(address);
        }
        return mapper.toResponse(profiles.save(profile));
    }

    @Override
    @Transactional
    public UserProfileResponse setStatus(UUID id, boolean active) {
        UserProfile profile = profiles.findById(id).orElseThrow(() -> new UserNotFoundException(id));
        profile.setActive(active);
        return mapper.toResponse(profiles.save(profile));
    }

    @Override
    @Transactional
    public void deactivate(UUID id) {
        setStatus(id, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserProfileResponse> doctors(UUID departmentId) {
        return profiles.findByDepartment_IdAndUserTypeAndActiveTrue(departmentId, UserType.DOCTOR)
                .stream().map(mapper::toResponse).toList();
    }

    private boolean hasAddress(UserProfileUpdateRequest r) {
        return r.addressLine1() != null || r.addressLine2() != null || r.city() != null || r.state() != null
                || r.postalCode() != null || r.country() != null;
    }

    private Department requireActiveDepartment(UUID departmentId) {
        Department department = departments.findById(departmentId)
                .orElseThrow(() -> new DepartmentNotFoundException(departmentId));
        if (!department.isActive()) throw new IllegalArgumentException("Department is inactive");
        return department;
    }

    private UserProfile requireCareTeamMember(UUID id) {
        UserProfile profile = profiles.findById(id).orElseThrow(() -> new UserNotFoundException(id));
        validateCareTeamType(profile.getUserType());
        return profile;
    }

    private void validateCareTeamType(UserType userType) {
        if (userType != null && !CARE_TEAM_TYPES.contains(userType)) {
            throw new IllegalArgumentException("User type is not a care-team staff type");
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
