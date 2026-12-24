package com.findback.category.dto;

import com.findback.category.Category;
import com.findback.category.RiskLevel;
import java.util.List;

public record CategoryResponse(
		Long id,
		String name,
		RiskLevel riskLevel,
		boolean idCard,
		int minQuestions,
		boolean requiresPublicPhoto,
		List<QuestionTemplateResponse> questionTemplates) {

	public static CategoryResponse from(Category category, List<QuestionTemplateResponse> templates) {
		return new CategoryResponse(
				category.getId(),
				category.getName(),
				category.getRiskLevel(),
				category.isIdCard(),
				category.getMinQuestions(),
				category.isRequiresPublicPhoto(),
				templates);
	}
}
