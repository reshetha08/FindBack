package com.findback.item;

import com.findback.auth.jwt.AuthUser;
import com.findback.item.dto.IdCardNoticeResponse;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class IdCardNoticeController {

	private final ItemService itemService;

	public IdCardNoticeController(ItemService itemService) {
		this.itemService = itemService;
	}

	@GetMapping("/id-card-notice")
	public List<IdCardNoticeResponse> getIdCardNotices(@AuthenticationPrincipal AuthUser currentUser) {
		return itemService.getMyIdCardNotices(currentUser.id());
	}
}
