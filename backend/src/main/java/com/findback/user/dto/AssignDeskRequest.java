package com.findback.user.dto;

import com.findback.user.Role;
import jakarta.validation.constraints.NotNull;

public record AssignDeskRequest(
		@NotNull Role role,
		Long deskId) {
}
