package com.chikitsaspace.userservice.controller;

import com.chikitsaspace.userservice.dto.request.DepartmentRequest;
import com.chikitsaspace.userservice.dto.response.DepartmentResponse;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.service.DepartmentService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {
    private final DepartmentService service;

    public DepartmentController(DepartmentService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('DEPARTMENT_MANAGE')")
    public DepartmentResponse create(@RequestBody @jakarta.validation.Valid DepartmentRequest request) {
        return service.create(request);
    }

    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('DEPARTMENT_VIEW') or hasAuthority('DEPARTMENT_MANAGE')")
    public List<DepartmentResponse> list() { return service.list(); }

    @GetMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('DEPARTMENT_VIEW') or hasAuthority('DEPARTMENT_MANAGE')")
    public DepartmentResponse get(@PathVariable UUID id) { return service.get(id); }

    @PutMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('DEPARTMENT_MANAGE')")
    public DepartmentResponse update(@PathVariable UUID id, @RequestBody @jakarta.validation.Valid DepartmentRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('DEPARTMENT_MANAGE')")
    public void deactivate(@PathVariable UUID id) { service.deactivate(id); }

    @GetMapping("/{id}/doctors")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('DOCTOR_DIRECTORY_VIEW')")
    public List<UserProfileResponse> doctors(@PathVariable UUID id) { return service.doctors(id); }
}
