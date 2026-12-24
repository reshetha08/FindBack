package com.findback.item.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransferItemRequest(
		@NotNull Long targetDeskId,
		@Size(max = 500) String reason) {
}
