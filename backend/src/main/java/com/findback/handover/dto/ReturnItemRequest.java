package com.findback.handover.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReturnItemRequest(
		@NotNull Boolean idVerified,
		@Size(max = 300) String exceptionReason) {
}
