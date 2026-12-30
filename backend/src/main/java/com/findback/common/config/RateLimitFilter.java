package com.findback.common.config;

import com.findback.auth.jwt.AuthUser;
import com.findback.common.exception.TooManyRequestsException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

public class RateLimitFilter extends OncePerRequestFilter {

	private final HandlerExceptionResolver exceptionResolver;
	private final Clock clock;
	private final int authPerMinute;
	private final int searchPerMinute;
	private final ConcurrentHashMap<String, CounterEntry> counters = new ConcurrentHashMap<>();
	private final AtomicLong lastEvictionMinute = new AtomicLong(-1);

	public RateLimitFilter(
			HandlerExceptionResolver exceptionResolver,
			Clock clock,
			int authPerMinute,
			int searchPerMinute) {
		this.exceptionResolver = exceptionResolver;
		this.clock = clock;
		this.authPerMinute = authPerMinute;
		this.searchPerMinute = searchPerMinute;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String method = request.getMethod();
		String path = request.getRequestURI();
		long epochSecond = clock.instant().getEpochSecond();
		long currentMinute = epochSecond / 60;

		String key = null;
		int limit = 0;

		if ("POST".equals(method) && ("/api/v1/auth/login".equals(path) || "/api/v1/auth/register".equals(path))) {
			key = "auth:" + resolveClientIp(request) + ":" + currentMinute;
			limit = authPerMinute;
		} else if ("GET".equals(method) && "/api/v1/items".equals(path)) {
			Authentication auth = SecurityContextHolder.getContext().getAuthentication();
			if (auth != null && auth.getPrincipal() instanceof AuthUser authUser) {
				key = "search:" + authUser.id() + ":" + currentMinute;
				limit = searchPerMinute;
			}
		}

		if (key == null) {
			filterChain.doFilter(request, response);
			return;
		}

		evictOldEntries(currentMinute);

		CounterEntry entry = counters.computeIfAbsent(key, ignored -> new CounterEntry(currentMinute));
		int count = entry.count.incrementAndGet();
		if (count > limit) {
			long retryAfterSeconds = Math.max(1, 60 - (epochSecond % 60));
			response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
			exceptionResolver.resolveException(
					request,
					response,
					null,
					new TooManyRequestsException("Too many requests. Please try again shortly."));
			return;
		}

		filterChain.doFilter(request, response);
	}

	private void evictOldEntries(long currentMinute) {
		long previous = lastEvictionMinute.get();
		if (currentMinute > previous && lastEvictionMinute.compareAndSet(previous, currentMinute)) {
			counters.entrySet().removeIf(entry -> entry.getValue().minuteBucket < currentMinute);
		}
	}

	private String resolveClientIp(HttpServletRequest request) {
		String forwardedFor = request.getHeader("X-Forwarded-For");
		if (forwardedFor != null && !forwardedFor.isBlank()) {
			int commaIdx = forwardedFor.indexOf(',');
			String first = commaIdx >= 0 ? forwardedFor.substring(0, commaIdx) : forwardedFor;
			String trimmed = first.trim();
			if (!trimmed.isEmpty()) {
				return trimmed;
			}
		}
		String remoteAddr = request.getRemoteAddr();
		return remoteAddr != null ? remoteAddr : "unknown";
	}

	private static final class CounterEntry {
		private final long minuteBucket;
		private final AtomicInteger count = new AtomicInteger(0);

		private CounterEntry(long minuteBucket) {
			this.minuteBucket = minuteBucket;
		}
	}
}
