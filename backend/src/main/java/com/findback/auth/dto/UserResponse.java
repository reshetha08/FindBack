package com.findback.auth.dto;

import com.findback.user.Role;
import com.findback.user.User;
import com.findback.user.UserStatus;

public record UserResponse(
		Long id,
		String email,
		String fullName,
		String regNo,
		String phone,
		Role role,
		Long deskId,
		String deskName,
		boolean emailVerified,
		UserStatus status) {

	public static UserResponse from(User user) {
		Long deskId = user.getDesk() != null ? user.getDesk().getId() : null;
		String deskName = user.getDesk() != null ? user.getDesk().getName() : null;
		return new UserResponse(
				user.getId(),
				user.getEmail(),
				user.getFullName(),
				user.getRegNo(),
				user.getPhone(),
				user.getRole(),
				deskId,
				deskName,
				user.isEmailVerified(),
				user.getStatus());
	}
}
