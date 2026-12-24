package com.findback.item.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ItemAnswerRequest(
		Long templateId,
		@Size(max = 300) String customQuestionText,
		Boolean hardToGuess,
		@NotBlank @Size(max = 500) String answerText) {
}
