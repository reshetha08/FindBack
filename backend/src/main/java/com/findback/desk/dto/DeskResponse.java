package com.findback.desk.dto;

import com.findback.desk.Desk;

public record DeskResponse(Long id, String name, String locationNote, boolean active) {

	public static DeskResponse from(Desk desk) {
		return new DeskResponse(desk.getId(), desk.getName(), desk.getLocationNote(), desk.isActive());
	}
}
