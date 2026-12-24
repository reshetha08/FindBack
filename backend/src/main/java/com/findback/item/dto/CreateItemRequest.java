package com.findback.item.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record CreateItemRequest(
		@NotNull Long categoryId,
		@NotNull Long placeId,
		@NotNull Long deskId,
		@NotNull LocalDate foundDate,
		@Size(max = 500) String publicDescription,
		@Size(max = 1000) String privateDescription,
		@Size(max = 500) String finderNote,
		@Size(max = 50) String idCardRegNo,
		@Valid List<ItemAnswerRequest> answers) {
}
