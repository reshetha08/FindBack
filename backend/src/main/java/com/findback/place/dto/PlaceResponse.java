package com.findback.place.dto;

import com.findback.place.Place;

public record PlaceResponse(Long id, String name, boolean active) {

	public static PlaceResponse from(Place place) {
		return new PlaceResponse(place.getId(), place.getName(), place.isActive());
	}
}
