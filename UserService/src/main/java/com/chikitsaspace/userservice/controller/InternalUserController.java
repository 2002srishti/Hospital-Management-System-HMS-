package com.chikitsaspace.userservice.controller;

import com.chikitsaspace.userservice.dto.request.UserProfileRequest;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Restricted provisioning API for trusted identity services. */
@RestController
@RequestMapping("/api/v1/internal/users")
@PreAuthorize("hasAuthority('USER_PROVISION')")
public class InternalUserController {
    private final UserProfileService profiles;

    public InternalUserController(UserProfileService profiles) { this.profiles = profiles; }

    @PostMapping({"/provision", "/provision/initial-admin"})
    @ResponseStatus(HttpStatus.CREATED)
    public UserProfileResponse provision(@Valid @RequestBody UserProfileRequest request) {
        return profiles.provision(request);
    }
}
