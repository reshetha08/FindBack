package com.findback.item.dto;

import com.findback.item.ItemAnswer;

public record ItemAnswerResponse(
		Long id,
		Long templateId,
		String questionText,
		boolean hardToGuess,
		String answerText) {

	public static ItemAnswerResponse from(ItemAnswer answer) {
		Long templateId = answer.getTemplate() != null ? answer.getTemplate().getId() : null;
		String questionText = answer.getTemplate() != null
				? answer.getTemplate().getQuestionText()
				: answer.getCustomQuestionText();
		return new ItemAnswerResponse(
				answer.getId(),
				templateId,
				questionText,
				answer.isHardToGuess(),
				answer.getAnswerText());
	}
}
