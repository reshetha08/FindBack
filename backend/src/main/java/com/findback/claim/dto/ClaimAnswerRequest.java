package com.findback.claim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClaimAnswerRequest(
		@NotNull Long questionId,
		@NotBlank @Size(max = 500) String answerText) {
}
