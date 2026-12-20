package com.chikitsaspace.userservice.controller;

import com.chikitsaspace.userservice.dto.request.UserProfileRequest;
import com.chikitsaspace.userservice.dto.request.UserProfileUpdateRequest;
import com.chikitsaspace.userservice.dto.request.UpdateMyProfileRequest;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.dto.response.UserEligibilityResponse;
import com.chikitsaspace.userservice.enums.UserType;
import com.chikitsaspace.userservice.service.UserProfileService;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@Validated
@RequestMapping("/api/v1")
public class UserProfileController {
    private final UserProfileService service;

    public UserProfileController(UserProfileService service) { this.service = service; }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('USER_PROVISION')")
    public UserProfileResponse create(@RequestBody @jakarta.validation.Valid UserProfileRequest request) {
        return service.create(request);
    }

    @GetMapping("/users")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canList(authentication, 'USER_VIEW')")
    public Page<UserProfileResponse> list(@RequestParam(required = false) UserType userType,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.search(userType, departmentId, null, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/users/search")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canList(authentication, 'USER_VIEW')")
    public Page<UserProfileResponse> search(@RequestParam(required = false) String q,
            @RequestParam(required = false) UserType userType,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.search(userType, departmentId, q, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/users/type/{userType}")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canList(authentication, 'USER_VIEW')")
    public Page<UserProfileResponse> byType(@PathVariable UserType userType,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.search(userType, null, null, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/users/me")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canAccessSelf(authentication, 'PROFILE_VIEW')")
    public UserProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
        return service.getCurrent(jwt.getSubject(), jwt.getClaimAsString("email"));
    }

    @PatchMapping("/users/me")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canAccessSelf(authentication, 'PROFILE_EDIT')")
    public UserProfileResponse updateMe(@AuthenticationPrincipal Jwt jwt,
            @RequestBody @jakarta.validation.Valid UpdateMyProfileRequest request) {
        UserProfileResponse profile = service.getCurrent(jwt.getSubject(), jwt.getClaimAsString("email"));
        return service.update(profile.id(), new UserProfileUpdateRequest(request.firstName(), request.lastName(),
                request.phone(), null, request.addressLine1(), request.addressLine2(), request.city(), request.state(),
                request.postalCode(), request.country()));
    }

    @GetMapping("/users/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canAccessProfile(authentication, 'USER_VIEW', #id)")
    public UserProfileResponse get(@PathVariable UUID id) { return service.get(id); }

    @GetMapping("/users/{id}/eligibility")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('PROFILE_ELIGIBILITY_VIEW')")
    public UserEligibilityResponse eligibility(@PathVariable UUID id) {
        UserProfileResponse profile = service.get(id);
        return new UserEligibilityResponse(profile.id(), profile.userType(), profile.active());
    }

    @PutMapping("/users/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canAccessProfile(authentication, 'USER_EDIT', #id)")
    public UserProfileResponse update(@PathVariable UUID id, @RequestBody UserProfileUpdateRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/users/{id}/status")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canList(authentication, 'USER_EDIT')")
    public UserProfileResponse status(@PathVariable UUID id, @RequestBody StatusRequest request) {
        return service.setStatus(id, request.active());
    }

    @DeleteMapping("/users/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@userScopeAuthorization.canList(authentication, 'USER_EDIT')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable UUID id) { service.deactivate(id); }

    public record StatusRequest(boolean active) { }
}
