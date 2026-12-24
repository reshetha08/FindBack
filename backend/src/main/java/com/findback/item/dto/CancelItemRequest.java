package com.findback.item.dto;

import jakarta.validation.constraints.Size;

public record CancelItemRequest(@Size(max = 500) String reason) {
}
