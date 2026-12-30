package com.findback.common.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.findback.auth.jwt.AuthUser;
import com.findback.common.exception.TooManyRequestsException;
import com.findback.user.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

class RateLimitFilterTest {

	@AfterEach
	void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}

	private static final class MutableClock extends Clock {
		private final AtomicReference<Instant> current;

		private MutableClock(Instant initial) {
			this.current = new AtomicReference<>(initial);
		}

		private void set(Instant instant) {
			current.set(instant);
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return current.get();
		}
	}

	private static final class RecordingResolver implements HandlerExceptionResolver {
		private Exception lastException;

		@Override
		public ModelAndView resolveException(
				jakarta.servlet.http.HttpServletRequest request,
				jakarta.servlet.http.HttpServletResponse response,
				Object handler,
				Exception ex) {
			this.lastException = ex;
			response.setStatus(429);
			return new ModelAndView();
		}
	}

	@Test
	void authLimitRejectsExtraRequestAndResetsNextMinute() throws Exception {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-27T10:00:15Z"));
		RecordingResolver resolver = new RecordingResolver();
		RateLimitFilter filter = new RateLimitFilter(resolver, clock, 3, 60);

		for (int i = 0; i < 3; i++) {
			MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
			request.setRemoteAddr("10.0.0.1");
			MockHttpServletResponse response = new MockHttpServletResponse();
			filter.doFilter(request, response, new MockFilterChain());
			assertEquals(200, response.getStatus());
		}

		MockHttpServletRequest blockedRequest = new MockHttpServletRequest("POST", "/api/v1/auth/login");
		blockedRequest.setRemoteAddr("10.0.0.1");
		MockHttpServletResponse blockedResponse = new MockHttpServletResponse();
		filter.doFilter(blockedRequest, blockedResponse, new MockFilterChain());
		assertEquals(429, blockedResponse.getStatus());
		assertNotNull(blockedResponse.getHeader("Retry-After"));
		assertEquals(TooManyRequestsException.class, resolver.lastException.getClass());

		// Move clock into the next minute and verify the counter resets.
		clock.set(Instant.parse("2026-12-27T10:01:05Z"));
		resolver.lastException = null;

		MockHttpServletRequest nextMinuteRequest = new MockHttpServletRequest("POST", "/api/v1/auth/login");
		nextMinuteRequest.setRemoteAddr("10.0.0.1");
		MockHttpServletResponse nextMinuteResponse = new MockHttpServletResponse();
		filter.doFilter(nextMinuteRequest, nextMinuteResponse, new MockFilterChain());
		assertEquals(200, nextMinuteResponse.getStatus());
		assertNull(resolver.lastException);
	}

	@Test
	void searchLimitRejectsExtraRequestPerUserAndResetsNextMinute() throws Exception {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-27T10:00:20Z"));
		RecordingResolver resolver = new RecordingResolver();
		RateLimitFilter filter = new RateLimitFilter(resolver, clock, 10, 2);

		AuthUser user = new AuthUser(42L, "user@test.com", Role.USER, null);
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken(user, null, List.of()));

		for (int i = 0; i < 2; i++) {
			MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/items");
			MockHttpServletResponse response = new MockHttpServletResponse();
			filter.doFilter(request, response, new MockFilterChain());
			assertEquals(200, response.getStatus());
		}

		MockHttpServletRequest blockedRequest = new MockHttpServletRequest("GET", "/api/v1/items");
		MockHttpServletResponse blockedResponse = new MockHttpServletResponse();
		filter.doFilter(blockedRequest, blockedResponse, new MockFilterChain());
		assertEquals(429, blockedResponse.getStatus());
		assertNotNull(blockedResponse.getHeader("Retry-After"));
		assertEquals(TooManyRequestsException.class, resolver.lastException.getClass());

		clock.set(Instant.parse("2026-12-27T10:01:01Z"));
		resolver.lastException = null;

		MockHttpServletRequest nextMinuteRequest = new MockHttpServletRequest("GET", "/api/v1/items");
		MockHttpServletResponse nextMinuteResponse = new MockHttpServletResponse();
		filter.doFilter(nextMinuteRequest, nextMinuteResponse, new MockFilterChain());
		assertEquals(200, nextMinuteResponse.getStatus());
		assertNull(resolver.lastException);
	}
}
