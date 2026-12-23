package com.chikitsaspace.userservice.dto.request;

import jakarta.validation.constraints.NotNull;

public record CareTeamMemberStatusRequest(@NotNull Boolean active) {
}
