package com.findback.claim.dto;

import jakarta.validation.Valid;
import java.util.List;

public record CreateClaimRequest(List<@Valid ClaimAnswerRequest> answers) {
}
