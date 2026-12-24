package com.findback.item.dto;

import com.findback.category.RiskLevel;
import com.findback.item.Item;
import com.findback.item.ItemStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record StaffItemResponse(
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
		Long finderId,
		String finderName,
		String finderEmail,
		String finderNote,
		LocalDate foundDate,
		String publicDescription,
		String privateDescription,
		String publicPhotoUrl,
		String privatePhotoUrl,
		String idCardRegNo,
		ItemStatus status,
		Long receivedById,
		String receivedByName,
		Instant receivedAt,
		Long returnedById,
		String returnedByName,
		Instant returnedAt,
		Instant closedAt,
		Long acceptedClaimId,
		List<ItemAnswerResponse> answers,
		Instant createdAt,
		Instant updatedAt) {

	public static StaffItemResponse from(Item item, List<ItemAnswerResponse> answers) {
		Long receivedById = item.getReceivedBy() != null ? item.getReceivedBy().getId() : null;
		String receivedByName = item.getReceivedBy() != null ? item.getReceivedBy().getFullName() : null;
		Long returnedById = item.getReturnedBy() != null ? item.getReturnedBy().getId() : null;
		String returnedByName = item.getReturnedBy() != null ? item.getReturnedBy().getFullName() : null;
		return new StaffItemResponse(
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
				item.getFinder().getId(),
				item.getFinder().getFullName(),
				item.getFinder().getEmail(),
				item.getFinderNote(),
				item.getFoundDate(),
				item.getPublicDescription(),
				item.getPrivateDescription(),
				item.getPublicPhotoUrl(),
				item.getPrivatePhotoUrl(),
				item.getIdCardRegNo(),
				item.getStatus(),
				receivedById,
				receivedByName,
				item.getReceivedAt(),
				returnedById,
				returnedByName,
				item.getReturnedAt(),
				item.getClosedAt(),
				item.getAcceptedClaimId(),
				answers,
				item.getCreatedAt(),
				item.getUpdatedAt());
	}
}
