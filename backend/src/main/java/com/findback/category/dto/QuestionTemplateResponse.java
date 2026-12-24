package com.findback.category.dto;

import com.findback.category.QuestionTemplate;

public record QuestionTemplateResponse(Long id, String questionText, boolean hardToGuess) {

	public static QuestionTemplateResponse from(QuestionTemplate template) {
		return new QuestionTemplateResponse(
				template.getId(),
				template.getQuestionText(),
				template.isHardToGuess());
	}
}
