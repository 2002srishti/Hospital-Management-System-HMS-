package com.chikitsaspace.userservice.service;

import com.chikitsaspace.userservice.dto.request.DepartmentRequest;
import com.chikitsaspace.userservice.dto.response.DepartmentResponse;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.entity.Department;
import com.chikitsaspace.userservice.enums.UserType;
import com.chikitsaspace.userservice.exception.DepartmentNotFoundException;
import com.chikitsaspace.userservice.mapper.DepartmentMapper;
import com.chikitsaspace.userservice.mapper.UserProfileMapper;
import com.chikitsaspace.userservice.repository.DepartmentRepository;
import com.chikitsaspace.userservice.repository.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentServiceImpl implements DepartmentService {
    private final DepartmentRepository departments;
    private final UserProfileRepository profiles;
    private final DepartmentMapper mapper;
    private final UserProfileMapper profileMapper;

    public DepartmentServiceImpl(DepartmentRepository departments, UserProfileRepository profiles,
                                 DepartmentMapper mapper, UserProfileMapper profileMapper) {
        this.departments = departments;
        this.profiles = profiles;
        this.mapper = mapper;
        this.profileMapper = profileMapper;
    }

    @Override @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        if (departments.existsByNameIgnoreCase(request.name())) throw new IllegalArgumentException("Department already exists");
        return mapper.toResponse(departments.save(mapper.toEntity(request)));
    }

    @Override @Transactional(readOnly = true)
    public List<DepartmentResponse> list() {
        return departments.findAll().stream().filter(Department::isActive).map(mapper::toResponse).toList();
    }

    @Override @Transactional(readOnly = true)
    public DepartmentResponse get(UUID id) { return mapper.toResponse(find(id)); }

    @Override @Transactional
    public DepartmentResponse update(UUID id, DepartmentRequest request) {
        Department d = find(id);
        d.setName(request.name().trim());
        d.setDescription(request.description());
        return mapper.toResponse(departments.save(d));
    }

    @Override @Transactional
    public void deactivate(UUID id) { Department d = find(id); d.setActive(false); departments.save(d); }

    @Override @Transactional(readOnly = true)
    public List<UserProfileResponse> doctors(UUID id) {
        find(id);
        return profiles.findByDepartment_IdAndUserTypeAndActiveTrue(id, UserType.DOCTOR)
                .stream().map(profileMapper::toResponse).toList();
    }

    private Department find(UUID id) { return departments.findById(id).orElseThrow(() -> new DepartmentNotFoundException(id)); }
}
