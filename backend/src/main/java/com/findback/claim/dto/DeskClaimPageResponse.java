package com.findback.claim.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record DeskClaimPageResponse(
		List<DeskClaimResponse> content,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static DeskClaimPageResponse from(Page<DeskClaimResponse> page) {
		return new DeskClaimPageResponse(
				page.getContent(),
				page.getNumber(),
				page.getSize(),
				page.getTotalElements(),
				page.getTotalPages());
	}
}
