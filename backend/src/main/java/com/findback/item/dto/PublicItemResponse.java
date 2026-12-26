package com.findback.item.dto;

import com.findback.category.RiskLevel;
import com.findback.item.Item;
import java.time.LocalDate;

public record PublicItemResponse(
		Long id,
		Long categoryId,
		String categoryName,
		RiskLevel riskLevel,
		Long placeId,
		String placeName,
		Long deskId,
		String deskName,
		LocalDate foundDate,
		String description,
		String publicPhotoUrl) {

	public static PublicItemResponse from(Item item) {
		boolean isHigh = item.getCategory().getRiskLevel() == RiskLevel.HIGH;
		String description = isHigh
				? item.getCategory().getName()
						+ " found at " + item.getPlace().getName()
						+ " on " + item.getFoundDate()
						+ ", held at " + item.getDesk().getName()
				: item.getPublicDescription();
		String publicPhotoUrl = isHigh ? null : item.getPublicPhotoUrl();
		return new PublicItemResponse(
				item.getId(),
				item.getCategory().getId(),
				item.getCategory().getName(),
				item.getCategory().getRiskLevel(),
				item.getPlace().getId(),
				item.getPlace().getName(),
				item.getDesk().getId(),
				item.getDesk().getName(),
				item.getFoundDate(),
				description,
				publicPhotoUrl);
	}
}
