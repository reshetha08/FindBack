package com.findback.auth.jwt;

import com.findback.user.Role;
import com.findback.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

	private final SecretKey signingKey;
	private final long expirationSeconds;

	public JwtService(
			@Value("${app.jwt.secret}") String secret,
			@Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
		byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
		if (keyBytes.length < 32) {
			throw new IllegalArgumentException("app.jwt.secret must be at least 32 bytes");
		}
		this.signingKey = Keys.hmacShaKeyFor(keyBytes);
		this.expirationSeconds = expirationMinutes * 60;
	}

	public String generateToken(User user) {
		Instant now = Instant.now();
		Instant expiry = now.plusSeconds(expirationSeconds);
		var builder = Jwts.builder()
				.subject(String.valueOf(user.getId()))
				.claim("email", user.getEmail())
				.claim("role", user.getRole().name())
				.issuedAt(Date.from(now))
				.expiration(Date.from(expiry));
		if (user.getDesk() != null) {
			builder.claim("deskId", user.getDesk().getId());
		}
		return builder.signWith(signingKey).compact();
	}

	public AuthUser parseToken(String token) {
		Claims claims = Jwts.parser()
				.verifyWith(signingKey)
				.build()
				.parseSignedClaims(token)
				.getPayload();
		Long userId = Long.parseLong(claims.getSubject());
		String email = claims.get("email", String.class);
		Role role = Role.valueOf(claims.get("role", String.class));
		Number deskClaim = claims.get("deskId", Number.class);
		Long deskId = deskClaim != null ? deskClaim.longValue() : null;
		return new AuthUser(userId, email, role, deskId);
	}

	public long getExpirationSeconds() {
		return expirationSeconds;
	}
}
