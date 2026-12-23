package com.chikitsaspace.authservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.authservice.enums.UserRole;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RoleServiceImplTest {
    @Test
    void roleOperationsDelegateToAuthService() {
        AuthService auth = mock(AuthService.class);
        RoleServiceImpl service = new RoleServiceImpl(auth);
        List<UserRole> roles = List.of(UserRole.DOCTOR);
        when(auth.getRoles("doctor-id")).thenReturn(roles);
        when(auth.setRoles("doctor-id", Set.of(UserRole.DOCTOR))).thenReturn(roles);

        assertEquals(roles, service.get("doctor-id"));
        assertEquals(roles, service.assign("doctor-id", Set.of(UserRole.DOCTOR)));
        assertEquals(roles, service.update("doctor-id", Set.of(UserRole.DOCTOR)));

        verify(auth).getRoles("doctor-id");
        verify(auth, times(2)).setRoles("doctor-id", Set.of(UserRole.DOCTOR));
    }
}
