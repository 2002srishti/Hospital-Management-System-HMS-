package com.chikitsaspace.userservice.controller;

import com.chikitsaspace.userservice.client.AppointmentServiceClient;
import com.chikitsaspace.userservice.dto.request.CareTeamMemberRequest;
import com.chikitsaspace.userservice.dto.request.CareTeamMemberStatusRequest;
import com.chikitsaspace.userservice.dto.request.CareTeamMemberUpdateRequest;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.enums.UserType;
import com.chikitsaspace.userservice.service.UserProfileService;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DirectoryController {
    private final UserProfileService profiles;
    private final AppointmentServiceClient appointments;

    public DirectoryController(UserProfileService profiles, AppointmentServiceClient appointments) {
        this.profiles = profiles;
        this.appointments = appointments;
    }

    @GetMapping("/care-team")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('CARE_TEAM_VIEW')")
    public Page<UserProfileResponse> careTeam(@RequestParam(required = false) String q,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) String specialization,
            @RequestParam(required = false) UserType staffType,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return profiles.searchCareTeam(staffType, active, departmentId, specialization, q,
                PageRequest.of(page, Math.min(size, 100)));
    }

    @PostMapping("/care-team")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('CARE_TEAM_MANAGE')")
    public org.springframework.http.ResponseEntity<UserProfileResponse> createCareTeamMember(
            @Valid @org.springframework.web.bind.annotation.RequestBody CareTeamMemberRequest request) {
        return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.CREATED)
                .body(profiles.createCareTeamMember(request));
    }

    @GetMapping("/care-team/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('CARE_TEAM_VIEW')")
    public UserProfileResponse careTeamMember(@PathVariable UUID id) {
        return profiles.getCareTeamMember(id);
    }

    @org.springframework.web.bind.annotation.PutMapping("/care-team/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('CARE_TEAM_MANAGE')")
    public UserProfileResponse updateCareTeamMember(@PathVariable UUID id,
            @Valid @org.springframework.web.bind.annotation.RequestBody CareTeamMemberUpdateRequest request) {
        return profiles.updateCareTeamMember(id, request);
    }

    @PatchMapping("/care-team/{id}/status")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('CARE_TEAM_MANAGE')")
    public UserProfileResponse careTeamMemberStatus(@PathVariable UUID id,
            @Valid @org.springframework.web.bind.annotation.RequestBody CareTeamMemberStatusRequest request) {
        return profiles.setCareTeamMemberStatus(id, request.active());
    }

    @GetMapping("/doctors")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('DOCTOR_DIRECTORY_VIEW')")
    public Page<UserProfileResponse> doctors(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return profiles.search(UserType.DOCTOR, null, null, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/doctors/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('DOCTOR_DIRECTORY_VIEW')")
    public UserProfileResponse doctor(@PathVariable UUID id) {
        UserProfileResponse response = profiles.get(id);
        if (response.userType() != UserType.DOCTOR) throw new IllegalArgumentException("User is not a doctor");
        return response;
    }

    @GetMapping("/doctors/department/{departmentId}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('DOCTOR_DIRECTORY_VIEW')")
    public Page<UserProfileResponse> doctorsByDepartment(@PathVariable UUID departmentId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return profiles.search(UserType.DOCTOR, departmentId, null, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/doctors/{id}/availability")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('DOCTOR_DIRECTORY_VIEW')")
    public Object doctorAvailability(@PathVariable UUID id) {
        doctor(id);
        return appointments.doctorAvailability(id);
    }

    @GetMapping("/patients")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canList(authentication, 'USER_VIEW')")
    public Page<UserProfileResponse> patients(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return profiles.search(UserType.PATIENT, null, null, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping({"/patients/{id}", "/patients/{id}/profile"})
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canAccessProfile(authentication, 'USER_VIEW', #id)")
    public UserProfileResponse patient(@PathVariable UUID id) {
        UserProfileResponse response = profiles.get(id);
        if (response.userType() != UserType.PATIENT) throw new IllegalArgumentException("User is not a patient");
        return response;
    }

    @GetMapping("/patients/{id}/appointments")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canAccessProfile(authentication, 'APPOINTMENT_VIEW', #id)")
    public Object patientAppointments(@PathVariable UUID id) {
        patient(id);
        return appointments.patientAppointments(id);
    }
}
