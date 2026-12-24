package com.findback.desk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDeskRequest(
		@NotBlank @Size(max = 120) String name,
		@Size(max = 255) String locationNote) {
}
