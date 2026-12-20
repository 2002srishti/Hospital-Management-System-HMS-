package com.chikitsaspace.userservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.userservice.dto.request.UserProfileRequest;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.entity.UserProfile;
import com.chikitsaspace.userservice.enums.UserType;
import com.chikitsaspace.userservice.mapper.UserProfileMapper;
import com.chikitsaspace.userservice.repository.DepartmentRepository;
import com.chikitsaspace.userservice.repository.UserProfileRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserProfileServiceImplTest {
    private final UserProfileRepository profiles = mock(UserProfileRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final UserProfileMapper mapper = mock(UserProfileMapper.class);
    private final UserProfileServiceImpl service = new UserProfileServiceImpl(profiles, departments, mapper);

    @Test
    void duplicateEmailIsRejectedBeforeSaving() {
        UserProfileRequest request = request("patient@example.com", "kc-user-1");
        when(profiles.existsByEmailIgnoreCase(request.email())).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service.create(request));
        verify(profiles, never()).save(org.mockito.ArgumentMatchers.any(UserProfile.class));
    }

    @Test
    void provisionReturnsExistingMatchingIdentityWithoutCreatingDuplicate() {
        UserProfile existing = new UserProfile();
        existing.setEmail("patient@example.com");
        existing.setUserType(UserType.PATIENT);
        UUID profileId = UUID.randomUUID();
        UserProfileResponse response = new UserProfileResponse(profileId, "Pat", "Patient",
                "patient@example.com", null, UserType.PATIENT, true, null, null, null, null);
        when(profiles.findByKeycloakUserId("kc-user-1")).thenReturn(Optional.of(existing));
        when(mapper.toResponse(existing)).thenReturn(response);

        UserProfileResponse actual = service.provision(request("PATIENT@example.com", "kc-user-1"));

        assertEquals(profileId, actual.id());
        verify(profiles, never()).save(org.mockito.ArgumentMatchers.any(UserProfile.class));
    }

    private UserProfileRequest request(String email, String keycloakId) {
        return new UserProfileRequest("Pat", "Patient", email, null, UserType.PATIENT,
                keycloakId, null, null, null, null, null, null, null);
    }
}
