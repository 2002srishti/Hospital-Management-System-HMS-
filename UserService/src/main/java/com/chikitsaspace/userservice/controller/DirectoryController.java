package com.chikitsaspace.userservice.controller;

import com.chikitsaspace.userservice.client.AppointmentServiceClient;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.enums.UserType;
import com.chikitsaspace.userservice.service.UserProfileService;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
