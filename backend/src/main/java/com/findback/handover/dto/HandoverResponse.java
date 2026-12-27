package com.findback.handover.dto;

import java.time.LocalDate;

public record HandoverResponse(
		Long claimId,
		ClaimantSummary claimant,
		HandoverItemSummary item) {

	public record ClaimantSummary(String fullName, String regNo) {
	}

	public record HandoverItemSummary(
			Long id,
			String referenceCode,
			String categoryName,
			String placeName,
			LocalDate foundDate,
			String privateDescription,
			String privatePhotoUrl) {
	}
}
