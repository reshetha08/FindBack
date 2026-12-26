package com.findback.item.dto;

import com.findback.item.Item;
import java.time.LocalDate;

public record IdCardNoticeResponse(String deskName, LocalDate foundDate) {

	public static IdCardNoticeResponse from(Item item) {
		return new IdCardNoticeResponse(item.getDesk().getName(), item.getFoundDate());
	}
}
