package com.findback.claim.dto;

import com.findback.category.RiskLevel;
import com.findback.claim.ClaimStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record DeskClaimResponse(
		Long claimId,
		ClaimStatus status,
		Instant createdAt,
		ClaimantSummary claimant,
		ClaimItemSummary item,
		List<AnswerComparisonResponse> comparison) {

	public record ClaimantSummary(Long id, String fullName, String regNo, String email) {
	}

	public record ClaimItemSummary(
			Long id,
			String referenceCode,
			String categoryName,
			RiskLevel riskLevel,
			String placeName,
			LocalDate foundDate,
			String privateDescription) {
	}

	public record AnswerComparisonResponse(
			String questionText,
			String finderAnswer,
			String claimantAnswer) {
	}
}
