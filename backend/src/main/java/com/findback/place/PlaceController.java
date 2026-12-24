package com.findback.place;

import com.findback.place.dto.PlaceResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/places")
public class PlaceController {

	private final PlaceRepository placeRepository;

	public PlaceController(PlaceRepository placeRepository) {
		this.placeRepository = placeRepository;
	}

	@GetMapping
	public List<PlaceResponse> listPlaces() {
		return placeRepository.findByActiveTrueOrderByNameAsc().stream()
				.map(PlaceResponse::from)
				.toList();
	}
}
