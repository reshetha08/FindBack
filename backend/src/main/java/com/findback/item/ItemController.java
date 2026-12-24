package com.findback.item;

import com.findback.auth.jwt.AuthUser;
import com.findback.item.dto.CreateItemRequest;
import com.findback.item.dto.FinderItemResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/items")
public class ItemController {

	private final ItemService itemService;

	public ItemController(ItemService itemService) {
		this.itemService = itemService;
	}

	@PostMapping
	public ResponseEntity<FinderItemResponse> createItem(
			@AuthenticationPrincipal AuthUser currentUser,
			@Valid @RequestBody CreateItemRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(itemService.createItem(currentUser, request));
	}

	@PostMapping(value = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public FinderItemResponse uploadPhoto(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id,
			@RequestParam PhotoType type,
			@RequestParam("file") MultipartFile file) {
		return itemService.uploadPhoto(currentUser, id, type, file);
	}

	@GetMapping("/mine")
	public List<FinderItemResponse> listMyItems(@AuthenticationPrincipal AuthUser currentUser) {
		return itemService.listMyItems(currentUser.id());
	}

	@PostMapping("/{id}/cancel")
	public FinderItemResponse cancelMyItem(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id) {
		return itemService.cancelByFinder(currentUser, id);
	}
}
