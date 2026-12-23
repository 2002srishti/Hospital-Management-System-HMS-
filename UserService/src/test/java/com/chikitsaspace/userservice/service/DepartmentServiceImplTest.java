package com.chikitsaspace.userservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.userservice.dto.request.DepartmentRequest;
import com.chikitsaspace.userservice.entity.Department;
import com.chikitsaspace.userservice.mapper.DepartmentMapper;
import com.chikitsaspace.userservice.mapper.UserProfileMapper;
import com.chikitsaspace.userservice.repository.DepartmentRepository;
import com.chikitsaspace.userservice.repository.UserProfileRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

class DepartmentServiceImplTest {
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final DepartmentMapper mapper = mock(DepartmentMapper.class);
    private final DepartmentServiceImpl service = new DepartmentServiceImpl(
            departments, mock(UserProfileRepository.class), mapper, mock(UserProfileMapper.class));

    @Test
    void duplicateDepartmentNamesAreRejectedBeforePersistence() {
        when(departments.existsByNameIgnoreCase("Cardiology")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.create(new DepartmentRequest("Cardiology", "Heart care")));

        verify(departments, never()).save(org.mockito.ArgumentMatchers.any(Department.class));
    }

    @Test
    void listExcludesInactiveDepartments() {
        Department active = new Department();
        Department inactive = new Department();
        inactive.setActive(false);
        when(departments.findAll()).thenReturn(List.of(active, inactive));

        assertEquals(1, service.list().size());

        verify(mapper).toResponse(active);
        verify(mapper, never()).toResponse(inactive);
    }
}
