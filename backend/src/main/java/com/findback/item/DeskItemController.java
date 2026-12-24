package com.findback.item;

import com.findback.auth.jwt.AuthUser;
import com.findback.item.dto.CancelItemRequest;
import com.findback.item.dto.StaffItemResponse;
import com.findback.item.dto.TransferItemRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/desk/items")
@PreAuthorize("hasRole('DESK_STAFF')")
public class DeskItemController {

	private final ItemService itemService;

	public DeskItemController(ItemService itemService) {
		this.itemService = itemService;
	}

	@GetMapping
	public List<StaffItemResponse> listDeskItems(
			@AuthenticationPrincipal AuthUser currentUser,
			@RequestParam(required = false) ItemStatus status) {
		return itemService.listDeskItems(currentUser, status);
	}

	@PostMapping("/{id}/receive")
	public StaffItemResponse receiveItem(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id) {
		return itemService.receiveItem(currentUser, id);
	}

	@PostMapping("/{id}/cancel")
	public StaffItemResponse cancelItem(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id,
			@Valid @RequestBody(required = false) CancelItemRequest request) {
		return itemService.cancelByStaff(currentUser, id, request);
	}

	@PostMapping("/{id}/transfer")
	public StaffItemResponse transferItem(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id,
			@Valid @RequestBody TransferItemRequest request) {
		return itemService.transferItem(currentUser, id, request);
	}
}
