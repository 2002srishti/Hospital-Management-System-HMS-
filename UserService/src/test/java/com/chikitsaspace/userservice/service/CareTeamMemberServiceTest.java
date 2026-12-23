package com.chikitsaspace.userservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.userservice.dto.request.CareTeamMemberRequest;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.entity.Department;
import com.chikitsaspace.userservice.entity.UserProfile;
import com.chikitsaspace.userservice.enums.UserType;
import com.chikitsaspace.userservice.mapper.UserProfileMapper;
import com.chikitsaspace.userservice.repository.DepartmentRepository;
import com.chikitsaspace.userservice.repository.UserProfileRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

class CareTeamMemberServiceTest {
    private final UserProfileRepository profiles = mock(UserProfileRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final UserProfileMapper mapper = mock(UserProfileMapper.class);
    private final UserProfileServiceImpl service = new UserProfileServiceImpl(profiles, departments, mapper);

    @Test
    void createsCareTeamProfileWithDepartmentAndClinicalDetails() {
        UUID departmentId = UUID.randomUUID();
        Department department = new Department();
        CareTeamMemberRequest request = new CareTeamMemberRequest("Asha", "Rao", "asha@example.com",
                "1234567890", UserType.DOCTOR, departmentId, "Cardiology", 8, new BigDecimal("725.50"));
        UserProfileResponse response = new UserProfileResponse(UUID.randomUUID(), "Asha", "Rao",
                "asha@example.com", "1234567890", UserType.DOCTOR, true, departmentId, "Cardiology",
                "Cardiology", 8, new BigDecimal("725.50"), null, null);
        when(profiles.existsByEmailIgnoreCase(request.email())).thenReturn(false);
        when(departments.findById(departmentId)).thenReturn(Optional.of(department));
        when(profiles.save(any(UserProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toResponse(any(UserProfile.class))).thenReturn(response);

        assertEquals(response, service.createCareTeamMember(request));

        ArgumentCaptor<UserProfile> profile = ArgumentCaptor.forClass(UserProfile.class);
        verify(profiles).save(profile.capture());
        assertEquals("asha@example.com", profile.getValue().getEmail());
        assertEquals(UserType.DOCTOR, profile.getValue().getUserType());
        assertEquals(department, profile.getValue().getDepartment());
        assertEquals("Cardiology", profile.getValue().getSpecialization());
        assertEquals(8, profile.getValue().getExperienceYears());
        assertEquals(new BigDecimal("725.50"), profile.getValue().getConsultationFee());
    }

    @Test
    void rejectsNonClinicalTypesBeforeWritingCareTeamProfile() {
        CareTeamMemberRequest request = new CareTeamMemberRequest("Pat", "Patient", "pat@example.com",
                null, UserType.PATIENT, UUID.randomUUID(), null, 0, BigDecimal.ZERO);

        assertThrows(IllegalArgumentException.class, () -> service.createCareTeamMember(request));

        verify(profiles, never()).save(any(UserProfile.class));
    }

    @Test
    void duplicateEmailReturnsConflictBeforeSaving() {
        CareTeamMemberRequest request = new CareTeamMemberRequest("Asha", "Rao", "asha@example.com",
                null, UserType.DOCTOR, UUID.randomUUID(), null, 0, BigDecimal.ZERO);
        when(profiles.existsByEmailIgnoreCase(request.email())).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.createCareTeamMember(request));

        assertEquals(409, error.getStatusCode().value());
        verify(profiles, never()).save(any(UserProfile.class));
    }

    @Test
    void rejectsAssignmentsToInactiveDepartments() {
        UUID departmentId = UUID.randomUUID();
        Department department = new Department();
        department.setActive(false);
        CareTeamMemberRequest request = new CareTeamMemberRequest("Asha", "Rao", "asha@example.com",
                null, UserType.NURSE, departmentId, null, 0, BigDecimal.ZERO);
        when(profiles.existsByEmailIgnoreCase(request.email())).thenReturn(false);
        when(departments.findById(departmentId)).thenReturn(Optional.of(department));

        assertThrows(IllegalArgumentException.class, () -> service.createCareTeamMember(request));

        verify(profiles, never()).save(any(UserProfile.class));
    }

    @Test
    void deactivatesCareTeamProfile() {
        UUID profileId = UUID.randomUUID();
        UserProfile profile = new UserProfile();
        profile.setUserType(UserType.DOCTOR);
        when(profiles.findById(profileId)).thenReturn(Optional.of(profile));
        when(profiles.save(profile)).thenReturn(profile);

        service.setCareTeamMemberStatus(profileId, false);

        assertFalse(profile.isActive());
        verify(profiles).save(profile);
    }
}
