package com.chikitsaspace.prescriptionservice.security;

import com.chikitsaspace.prescriptionservice.client.UserServiceClient;
import com.chikitsaspace.prescriptionservice.config.AuthorizationScope;
import com.chikitsaspace.prescriptionservice.config.RolePermissionConfig;
import com.chikitsaspace.prescriptionservice.repository.PrescriptionRepository;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("prescriptionScopeAuthorization")
public class PrescriptionScopeAuthorization {
    private final RolePermissionConfig permissions;
    private final UserServiceClient users;
    private final PrescriptionRepository prescriptions;

    public PrescriptionScopeAuthorization(RolePermissionConfig permissions, UserServiceClient users,
            PrescriptionRepository prescriptions) {
        this.permissions = permissions;
        this.users = users;
        this.prescriptions = prescriptions;
    }

    public boolean canSearch(Authentication auth, String permission, UUID patientId, UUID doctorId) {
        AuthorizationScope scope = scope(auth, permission);
        if (scope == AuthorizationScope.ALL) return true;
        if (scope != AuthorizationScope.SELF) return false;
        UUID self = selfId();
        if (patientId == null) return doctorId != null && doctorId.equals(self);
        if (patientId.equals(self)) return true;
        return doctorId != null && doctorId.equals(self)
                && prescriptions.existsByPatientIdAndDoctorId(patientId, self);
    }

    public boolean canRead(Authentication auth, String permission, UUID id) {
        AuthorizationScope scope = scope(auth, permission);
        if (scope == AuthorizationScope.ALL) return true;
        if (scope != AuthorizationScope.SELF) return false;
        UUID self = selfId();
        return prescriptions.findById(id).map(p -> self.equals(p.getPatientId()) || self.equals(p.getDoctorId())).orElse(false);
    }

    public boolean canReadAppointment(Authentication auth, String permission, UUID appointmentId) {
        AuthorizationScope scope = scope(auth, permission);
        if (scope == AuthorizationScope.ALL) return true;
        if (scope != AuthorizationScope.SELF) return false;
        UUID self = selfId();
        return prescriptions.findByAppointmentId(appointmentId)
                .map(p -> self.equals(p.getPatientId()) || self.equals(p.getDoctorId())).orElse(false);
    }

    public boolean canCreate(Authentication auth, String permission, UUID doctorId) {
        AuthorizationScope scope = scope(auth, permission);
        return scope == AuthorizationScope.ALL || (scope == AuthorizationScope.SELF && selfId().equals(doctorId));
    }

    public boolean canEdit(Authentication auth, String permission, UUID id) {
        AuthorizationScope scope = scope(auth, permission);
        if (scope == AuthorizationScope.ALL) return true;
        return scope == AuthorizationScope.SELF && prescriptions.findById(id)
                .map(p -> selfId().equals(p.getDoctorId())).orElse(false);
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
