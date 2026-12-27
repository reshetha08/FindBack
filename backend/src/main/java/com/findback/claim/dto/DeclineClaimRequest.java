package com.findback.claim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeclineClaimRequest(
		@NotBlank @Size(min = 3, max = 200) String reason) {
}
