package com.chikitsaspace.userservice.service;

import com.chikitsaspace.userservice.dto.request.UserProfileRequest;
import com.chikitsaspace.userservice.dto.request.UserProfileUpdateRequest;
import com.chikitsaspace.userservice.dto.request.CareTeamMemberRequest;
import com.chikitsaspace.userservice.dto.request.CareTeamMemberUpdateRequest;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.enums.UserType;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserProfileService {
    UserProfileResponse create(UserProfileRequest request);
    UserProfileResponse provision(UserProfileRequest request);
    UserProfileResponse get(UUID id);
    UserProfileResponse getCurrent(String subject, String email);
    Page<UserProfileResponse> search(UserType type, UUID departmentId, String query, Pageable pageable);
    Page<UserProfileResponse> searchCareTeam(UserType staffType, Boolean active, UUID departmentId,
            String specialization, String query, Pageable pageable);
    UserProfileResponse createCareTeamMember(CareTeamMemberRequest request);
    UserProfileResponse getCareTeamMember(UUID id);
    UserProfileResponse updateCareTeamMember(UUID id, CareTeamMemberUpdateRequest request);
    UserProfileResponse setCareTeamMemberStatus(UUID id, boolean active);
    UserProfileResponse update(UUID id, UserProfileUpdateRequest request);
    UserProfileResponse setStatus(UUID id, boolean active);
    void deactivate(UUID id);
    List<UserProfileResponse> doctors(UUID departmentId);
}
