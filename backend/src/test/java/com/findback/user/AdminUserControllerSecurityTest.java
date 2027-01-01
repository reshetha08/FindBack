package com.findback.user;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.findback.auth.dto.UserResponse;
import com.findback.auth.jwt.AuthUser;
import com.findback.auth.jwt.JwtFilter;
import com.findback.auth.jwt.JwtService;
import com.findback.common.config.SecurityConfig;
import com.findback.desk.Desk;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

@WebMvcTest(AdminUserController.class)
@Import({SecurityConfig.class, JwtFilter.class, AdminUserControllerSecurityTest.ClockTestConfig.class})
class AdminUserControllerSecurityTest {

	@TestConfiguration
	static class ClockTestConfig {
		@Bean
		Clock clock() {
			return Clock.fixed(Instant.parse("2026-12-31T10:00:00Z"), ZoneOffset.UTC);
		}
		@Bean
		FilterRegistrationBean<JwtFilter> jwtFilterRegistration(JwtFilter filter) {
			FilterRegistrationBean<JwtFilter> registration = new FilterRegistrationBean<>(filter);
			registration.setEnabled(false);
			return registration;
		}
	}

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UserService userService;

	@MockitoBean
	private JwtService jwtService;

	@MockitoBean
	private UserRepository userRepository;

	private static final String BODY = """
			{
			  "fullName": "Desk Staff",
			  "email": "staff@college.edu",
			  "temporaryPassword": "TempPassword123",
			  "deskId": 1
			}
			""";

	private User mockActiveUser(Long id, String email, Role role, Desk desk) {
		User user = new User(email, "hash", "Test User", null, null);
		user.setRole(role);
		user.setDesk(desk);
		user.setEmailVerified(true);
		user.setStatus(UserStatus.ACTIVE);
		ReflectionTestUtils.setField(user, "id", id);
		return user;
	}

	@Test
	void studentCannotCreateDeskStaff() throws Exception {
		User student = mockActiveUser(1L, "student@college.edu", Role.USER, null);
		when(jwtService.parseToken("student-token")).thenReturn(new AuthUser(1L, "student@college.edu", Role.USER, null));
		when(userRepository.findByIdWithDesk(1L)).thenReturn(Optional.of(student));

		mockMvc.perform(post("/api/v1/admin/users")
						.header("Authorization", "Bearer student-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content(BODY))
				.andExpect(status().isForbidden());
	}

	@Test
	void deskStaffCannotCreateDeskStaff() throws Exception {
		Desk desk = new Desk("Library desk", "Entrance");
		ReflectionTestUtils.setField(desk, "id", 1L);
		User staff = mockActiveUser(2L, "staff@college.edu", Role.DESK_STAFF, desk);
		when(jwtService.parseToken("staff-token")).thenReturn(new AuthUser(2L, "staff@college.edu", Role.DESK_STAFF, 1L));
		when(userRepository.findByIdWithDesk(2L)).thenReturn(Optional.of(staff));

		mockMvc.perform(post("/api/v1/admin/users")
						.header("Authorization", "Bearer staff-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content(BODY))
				.andExpect(status().isForbidden());
	}

	@Test
	void coordinatorCanCreateDeskStaff() throws Exception {
		User coordinator = mockActiveUser(3L, "coord@college.edu", Role.COORDINATOR, null);
		when(jwtService.parseToken("coord-token")).thenReturn(new AuthUser(3L, "coord@college.edu", Role.COORDINATOR, null));
		when(userRepository.findByIdWithDesk(3L)).thenReturn(Optional.of(coordinator));
		when(userService.createDeskStaff(eq(3L), any())).thenReturn(new UserResponse(
				10L, "staff@college.edu", "Desk Staff", null, null, Role.DESK_STAFF, 1L, "Library desk", true, UserStatus.ACTIVE));

		mockMvc.perform(post("/api/v1/admin/users")
						.header("Authorization", "Bearer coord-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content(BODY))
				.andExpect(status().isCreated());
	}
}
