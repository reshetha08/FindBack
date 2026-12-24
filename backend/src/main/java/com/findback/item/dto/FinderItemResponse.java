package com.findback.item.dto;

import com.findback.category.RiskLevel;
import com.findback.item.Item;
import com.findback.item.ItemStatus;
import java.time.Instant;
import java.time.LocalDate;

public record FinderItemResponse(
		Long id,
		String referenceCode,
		Long categoryId,
		String categoryName,
		RiskLevel riskLevel,
		boolean idCard,
		Long placeId,
		String placeName,
		Long deskId,
		String deskName,
		LocalDate foundDate,
		String publicDescription,
		String privateDescription,
		String publicPhotoUrl,
		String privatePhotoUrl,
		String idCardRegNo,
		String finderNote,
		ItemStatus status,
		int questionCount,
		Instant createdAt,
		Instant updatedAt) {

	public static FinderItemResponse from(Item item, int questionCount) {
		return new FinderItemResponse(
				item.getId(),
				item.getReferenceCode(),
				item.getCategory().getId(),
				item.getCategory().getName(),
				item.getCategory().getRiskLevel(),
				item.getCategory().isIdCard(),
				item.getPlace().getId(),
				item.getPlace().getName(),
				item.getDesk().getId(),
				item.getDesk().getName(),
				item.getFoundDate(),
				item.getPublicDescription(),
				item.getPrivateDescription(),
				item.getPublicPhotoUrl(),
				item.getPrivatePhotoUrl(),
				item.getIdCardRegNo(),
				item.getFinderNote(),
				item.getStatus(),
				questionCount,
				item.getCreatedAt(),
				item.getUpdatedAt());
	}
}
