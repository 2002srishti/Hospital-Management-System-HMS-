package com.chikitsaspace.appointmentservice.security;

import com.chikitsaspace.appointmentservice.client.PatientServiceClient;
import com.chikitsaspace.appointmentservice.config.AuthorizationScope;
import com.chikitsaspace.appointmentservice.repository.AppointmentRepository;
import com.chikitsaspace.appointmentservice.repository.DoctorAvailabilityRepository;
import com.chikitsaspace.appointmentservice.config.RolePermissionConfig;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Enforces SELF scopes against the profile ID linked to the caller's Keycloak token. */
@Component("appointmentScopeAuthorization")
public class AppointmentScopeAuthorization {
    private final RolePermissionConfig permissions;
    private final PatientServiceClient users;
    private final AppointmentRepository appointments;
    private final DoctorAvailabilityRepository availability;

    public AppointmentScopeAuthorization(RolePermissionConfig permissions, PatientServiceClient users,
            AppointmentRepository appointments, DoctorAvailabilityRepository availability) {
        this.permissions = permissions;
        this.users = users;
        this.appointments = appointments;
        this.availability = availability;
    }

    public boolean canCreate(Authentication auth, String permission, UUID patientId) {
        AuthorizationScope scope = scope(auth, permission);
        return scope == AuthorizationScope.ALL || (scope == AuthorizationScope.SELF && selfId().equals(patientId));
    }

    public boolean canSearch(Authentication auth, String permission, UUID patientId, UUID doctorId) {
        AuthorizationScope scope = scope(auth, permission);
        if (scope == AuthorizationScope.ALL) return true;
        if (scope != AuthorizationScope.SELF) return false;
        UUID self = selfId();
        if (patientId == null) return doctorId != null && doctorId.equals(self);
        if (patientId.equals(self)) return doctorId == null || doctorId.equals(self);
        return doctorId != null && doctorId.equals(self)
                && appointments.existsByPatientIdAndDoctorId(patientId, self);
    }

    public boolean canAccessPatient(Authentication auth, String permission, UUID patientId) {
        AuthorizationScope scope = scope(auth, permission);
        if (scope == AuthorizationScope.ALL) return true;
        if (scope != AuthorizationScope.SELF) return false;
        UUID self = selfId();
        return self.equals(patientId) || appointments.existsByPatientIdAndDoctorId(patientId, self);
    }

    public boolean canAccessDoctor(Authentication auth, String permission, UUID doctorId) {
        AuthorizationScope scope = scope(auth, permission);
        return scope == AuthorizationScope.ALL || (scope == AuthorizationScope.SELF && selfId().equals(doctorId));
    }

    public boolean canAccessAppointment(Authentication auth, String permission, UUID appointmentId) {
        AuthorizationScope scope = scope(auth, permission);
        if (scope == AuthorizationScope.ALL) return true;
        if (scope != AuthorizationScope.SELF) return false;
        UUID self = selfId();
        return appointments.findById(appointmentId).map(a -> self.equals(a.getPatientId()) || self.equals(a.getDoctorId())).orElse(false);
    }

    public boolean canManageAvailability(Authentication auth, String permission, UUID doctorId) {
        return canAccessDoctor(auth, permission, doctorId);
    }

    public boolean canUpdateAvailability(Authentication auth, String permission, UUID availabilityId, UUID requestedDoctorId) {
        AuthorizationScope scope = scope(auth, permission);
        if (scope == AuthorizationScope.ALL) return true;
        if (scope != AuthorizationScope.SELF || !selfId().equals(requestedDoctorId)) return false;
        return availability.findById(availabilityId).map(a -> requestedDoctorId.equals(a.getDoctorId())).orElse(false);
    }

    public boolean canManageAvailabilityById(Authentication auth, String permission, UUID id) {
        AuthorizationScope scope = scope(auth, permission);
        if (scope == AuthorizationScope.ALL) return true;
        if (scope != AuthorizationScope.SELF) return false;
        return availability.findById(id).map(a -> selfId().equals(a.getDoctorId())).orElse(false);
    }

    private UUID selfId() {
        Object id = users.getCurrentUser().get("id");
        if (id == null) throw new org.springframework.security.access.AccessDeniedException("Caller profile is unavailable");
        return UUID.fromString(id.toString());
    }

    private AuthorizationScope scope(Authentication auth, String permission) {
        if (auth == null || !auth.isAuthenticated()) return null;
        AuthorizationScope result = null;
        for (var authority : auth.getAuthorities()) {
            String name = authority.getAuthority();
            if (name != null && name.startsWith("ROLE_")) {
                AuthorizationScope candidate = permissions.getScopeForPermission(name.substring(5), permission);
                if (candidate == AuthorizationScope.ALL) return candidate;
                if (candidate == AuthorizationScope.SELF) result = candidate;
            }
        }
        return result;
    }
}
