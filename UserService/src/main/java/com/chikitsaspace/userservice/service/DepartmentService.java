package com.chikitsaspace.userservice.service;

import com.chikitsaspace.userservice.dto.request.DepartmentRequest;
import com.chikitsaspace.userservice.dto.response.DepartmentResponse;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import java.util.List;
import java.util.UUID;

public interface DepartmentService {
    DepartmentResponse create(DepartmentRequest request);
    List<DepartmentResponse> list();
    DepartmentResponse get(UUID id);
    DepartmentResponse update(UUID id, DepartmentRequest request);
    void deactivate(UUID id);
    List<UserProfileResponse> doctors(UUID id);
}
