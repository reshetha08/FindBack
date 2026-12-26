package com.findback.item.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record PublicItemPageResponse(
		List<PublicItemResponse> content,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static PublicItemPageResponse from(Page<PublicItemResponse> page) {
		return new PublicItemPageResponse(
				page.getContent(),
				page.getNumber(),
				page.getSize(),
				page.getTotalElements(),
				page.getTotalPages());
	}
}
