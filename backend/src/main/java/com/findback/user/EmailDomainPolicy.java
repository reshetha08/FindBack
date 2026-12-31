package com.findback.user;

import com.findback.common.exception.RuleViolationException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class EmailDomainPolicy {

	private EmailDomainPolicy() {
	}

	public static String normalizeEmail(String raw) {
		return raw.trim().toLowerCase(Locale.ROOT);
	}

	public static List<String> parseDomains(String raw) {
		if (raw == null || raw.isBlank()) {
			return List.of();
		}
		return Arrays.stream(raw.split(","))
				.map(String::trim)
				.filter(s -> !s.isEmpty())
				.map(s -> s.toLowerCase(Locale.ROOT))
				.toList();
	}

	public static void checkAllowedDomain(String normalizedEmail, List<String> allowedDomains) {
		if (allowedDomains.isEmpty()) {
			return;
		}
		int atIndex = normalizedEmail.lastIndexOf('@');
		String domain = atIndex >= 0 ? normalizedEmail.substring(atIndex + 1) : "";
		if (!allowedDomains.contains(domain)) {
			throw new RuleViolationException("Registration requires a college email address");
		}
	}
}
