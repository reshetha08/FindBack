package com.findback.claim.dto;

import com.findback.claim.Claim;
import com.findback.claim.ClaimStatus;
import java.time.Instant;
import java.time.LocalDate;

public record ClaimResponse(
		Long id,
		Long itemId,
		ClaimStatus status,
		Instant createdAt,
		String categoryName,
		String placeName,
		String deskName,
		LocalDate foundDate,
		String declineReason) {

	public static ClaimResponse from(Claim claim) {
		return new ClaimResponse(
				claim.getId(),
				claim.getItem().getId(),
				claim.getStatus(),
				claim.getCreatedAt(),
				claim.getItem().getCategory().getName(),
				claim.getItem().getPlace().getName(),
				claim.getItem().getDesk().getName(),
				claim.getItem().getFoundDate(),
				claim.getDeclineReason());
	}
}
