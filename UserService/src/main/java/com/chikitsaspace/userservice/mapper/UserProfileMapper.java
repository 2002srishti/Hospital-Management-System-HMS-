package com.chikitsaspace.userservice.mapper;

import com.chikitsaspace.userservice.dto.request.UserProfileRequest;
import com.chikitsaspace.userservice.dto.response.UserProfileResponse;
import com.chikitsaspace.userservice.entity.Address;
import com.chikitsaspace.userservice.entity.Department;
import com.chikitsaspace.userservice.entity.UserProfile;
import org.springframework.stereotype.Component;

@Component
public class UserProfileMapper {
    public UserProfile toEntity(UserProfileRequest request, Department department) {
        UserProfile profile = new UserProfile();
        profile.setKeycloakUserId(request.keycloakUserId());
        profile.setFirstName(request.firstName().trim());
        profile.setLastName(request.lastName().trim());
        profile.setEmail(request.email().trim().toLowerCase());
        profile.setPhone(request.phone());
        profile.setUserType(request.userType());
        profile.setExperienceYears(0);
        profile.setConsultationFee(java.math.BigDecimal.ZERO);
        profile.setDepartment(department);
        if (request.addressLine1() != null || request.city() != null) {
            Address address = new Address();
            address.setLine1(request.addressLine1());
            address.setLine2(request.addressLine2());
            address.setCity(request.city());
            address.setState(request.state());
            address.setPostalCode(request.postalCode());
            address.setCountry(request.country());
            profile.setAddress(address);
        }
        return profile;
    }

    public UserProfileResponse toResponse(UserProfile profile) {
        Department department = profile.getDepartment();
        return new UserProfileResponse(profile.getId(), profile.getFirstName(), profile.getLastName(),
                profile.getEmail(), profile.getPhone(), profile.getUserType(), profile.isActive(),
                department == null ? null : department.getId(),
                department == null ? null : department.getName(), profile.getSpecialization(),
                profile.getExperienceYears(), profile.getConsultationFee(), profile.getCreatedAt(), profile.getUpdatedAt());
    }
}
