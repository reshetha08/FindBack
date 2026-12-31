package com.findback.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateDeskStaffRequest(
		@NotBlank @Size(max = 150) String fullName,
		@NotBlank @Email @Size(max = 255) String email,
		@NotBlank @Size(min = 8, max = 100) String temporaryPassword,
		@NotNull Long deskId,
		@Size(max = 30) String phone) {
}
