package com.findback.auth.jwt;

import com.findback.user.Role;

public record AuthUser(Long id, String email, Role role, Long deskId) {
}
