package com.findback.desk.dto;

import jakarta.validation.constraints.Size;

public record UpdateDeskRequest(
		@Size(max = 120) String name,
		@Size(max = 255) String locationNote,
		Boolean active) {
}
