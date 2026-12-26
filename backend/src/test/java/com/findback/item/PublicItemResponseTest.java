package com.findback.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.findback.category.Category;
import com.findback.category.RiskLevel;
import com.findback.desk.Desk;
import com.findback.item.dto.PublicItemResponse;
import com.findback.place.Place;
import com.findback.user.User;
import java.lang.reflect.RecordComponent;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class PublicItemResponseTest {

	private static final Set<String> ALLOWED_FIELDS = Set.of(
			"id",
			"categoryId",
			"categoryName",
			"riskLevel",
			"placeId",
			"placeName",
			"deskId",
			"deskName",
			"foundDate",
			"description",
			"publicPhotoUrl");

	private Item createItem(RiskLevel riskLevel, String categoryName, String publicDesc, String publicPhoto) {
		User finder = new User("finder@test.com", "secret-hash", "Secret Finder", "23CSE999", "9999999999");
		Category category = new Category(categoryName, riskLevel, false, 0, riskLevel != RiskLevel.HIGH);
		Place place = new Place("Library");
		Desk desk = new Desk("Library desk", "Entrance");
		Item item = new Item(
				"F-1042",
				finder,
				"Visitor dropped it off",
				category,
				place,
				desk,
				LocalDate.of(2026, 12, 23),
				publicDesc,
				"SECRET private details",
				null);
		item.setPublicPhotoUrl(publicPhoto);
		item.setPrivatePhotoUrl("https://example.invalid/private/secret.jpg");
		return item;
	}

	@Test
	void publicItemResponseExposesOnlyAllowedFields() {
		Set<String> actualFields = Arrays.stream(PublicItemResponse.class.getRecordComponents())
				.map(RecordComponent::getName)
				.collect(Collectors.toSet());
		assertEquals(ALLOWED_FIELDS, actualFields);
	}

	@Test
	void lowItemUsesPublicDescriptionAndPublicPhoto() {
		Item item = createItem(RiskLevel.LOW, "Water bottle", "Blue bottle", "https://example.invalid/public/bottle.jpg");

		PublicItemResponse response = PublicItemResponse.from(item);

		assertEquals(RiskLevel.LOW, response.riskLevel());
		assertEquals("Blue bottle", response.description());
		assertEquals("https://example.invalid/public/bottle.jpg", response.publicPhotoUrl());
	}

	@Test
	void mediumItemUsesPublicDescriptionAndPublicPhoto() {
		Item item = createItem(RiskLevel.MEDIUM, "Earphones", "Wireless case", "https://example.invalid/public/earphones.jpg");

		PublicItemResponse response = PublicItemResponse.from(item);

		assertEquals(RiskLevel.MEDIUM, response.riskLevel());
		assertEquals("Wireless case", response.description());
		assertEquals("https://example.invalid/public/earphones.jpg", response.publicPhotoUrl());
	}

	@Test
	void highItemUsesSystemBuiltTextAndNoPublicPhoto() {
		Item item = createItem(RiskLevel.HIGH, "Phone", "Should never appear", "https://example.invalid/public/phone.jpg");

		PublicItemResponse response = PublicItemResponse.from(item);

		assertEquals(RiskLevel.HIGH, response.riskLevel());
		assertEquals("Phone found at Library on 2026-12-23, held at Library desk", response.description());
		assertNull(response.publicPhotoUrl());
	}
}
