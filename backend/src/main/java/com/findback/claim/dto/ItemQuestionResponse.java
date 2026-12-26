package com.findback.claim.dto;

import com.findback.item.ItemAnswer;

public record ItemQuestionResponse(Long questionId, String questionText) {

	public static ItemQuestionResponse from(ItemAnswer itemAnswer) {
		String questionText = itemAnswer.getTemplate() != null
				? itemAnswer.getTemplate().getQuestionText()
				: itemAnswer.getCustomQuestionText();
		return new ItemQuestionResponse(itemAnswer.getId(), questionText);
	}
}
