package com.chikitsaspace.userservice.mapper;

import com.chikitsaspace.userservice.dto.request.DepartmentRequest;
import com.chikitsaspace.userservice.dto.response.DepartmentResponse;
import com.chikitsaspace.userservice.entity.Department;
import org.springframework.stereotype.Component;

@Component
public class DepartmentMapper {
    public Department toEntity(DepartmentRequest request) {
        Department department = new Department();
        department.setName(request.name().trim());
        department.setDescription(request.description());
        return department;
    }

    public DepartmentResponse toResponse(Department department) {
        return new DepartmentResponse(department.getId(), department.getName(), department.getDescription(),
                department.isActive(), department.getCreatedAt(), department.getUpdatedAt());
    }
}
