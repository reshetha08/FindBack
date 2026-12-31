package com.findback.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.findback.auth.dto.UserResponse;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.ConflictException;
import com.findback.common.exception.NotFoundException;
import com.findback.common.exception.RuleViolationException;
import com.findback.desk.Desk;
import com.findback.desk.DeskRepository;
import com.findback.user.dto.CreateDeskStaffRequest;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private DeskRepository deskRepository;

	@Mock
	private AuditService auditService;

	private PasswordEncoder passwordEncoder;
	private UserService userService;

	@BeforeEach
	void setUp() {
		passwordEncoder = new BCryptPasswordEncoder();
		userService = new UserService(userRepository, deskRepository, passwordEncoder, auditService, "college.edu");
	}

	private Desk desk(Long id, String name, boolean active) {
		Desk desk = new Desk(name, "Entrance");
		desk.setActive(active);
		ReflectionTestUtils.setField(desk, "id", id);
		return desk;
	}

	@Test
	void createDeskStaffSuccessNormalizesEmailHashesPasswordAndAudits() {
		Desk desk = desk(1L, "Library desk", true);
		when(userRepository.existsByEmailIgnoreCase("staff@college.edu")).thenReturn(false);
		when(deskRepository.findById(1L)).thenReturn(Optional.of(desk));
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
			User saved = invocation.getArgument(0);
			ReflectionTestUtils.setField(saved, "id", 42L);
			return saved;
		});

		CreateDeskStaffRequest request = new CreateDeskStaffRequest(
				"  Library Staff  ",
				"  STAFF@COLLEGE.EDU ",
				"TempPass123",
				1L,
				"9876543210");

		UserResponse response = userService.createDeskStaff(99L, request);

		assertEquals(42L, response.id());
		assertEquals("staff@college.edu", response.email());
		assertEquals("Library Staff", response.fullName());
		assertEquals(Role.DESK_STAFF, response.role());
		assertEquals(1L, response.deskId());
		assertTrue(response.emailVerified());
		assertEquals(UserStatus.ACTIVE, response.status());

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());
		String storedHash = userCaptor.getValue().getPasswordHash();
		assertNotEquals("TempPass123", storedHash);
		assertTrue(passwordEncoder.matches("TempPass123", storedHash));

		@SuppressWarnings("unchecked")
		ArgumentCaptor<Map<String, Object>> detailsCaptor = ArgumentCaptor.forClass(Map.class);
		verify(auditService).log(eq(99L), eq("USER_DESK_STAFF_CREATED"), eq("USER"), eq(42L), detailsCaptor.capture());
		assertEquals("staff@college.edu", detailsCaptor.getValue().get("email"));
		assertEquals("DESK_STAFF", detailsCaptor.getValue().get("role"));
		assertEquals(1L, detailsCaptor.getValue().get("deskId"));
		assertTrue(!detailsCaptor.getValue().toString().contains("TempPass123"));
	}

	@Test
	void createDeskStaffRejectsDuplicateEmail() {
		when(userRepository.existsByEmailIgnoreCase("staff@college.edu")).thenReturn(true);

		CreateDeskStaffRequest request = new CreateDeskStaffRequest(
				"Library Staff", "staff@college.edu", "TempPass123", 1L, null);

		assertThrows(ConflictException.class, () -> userService.createDeskStaff(99L, request));
		verify(userRepository, never()).save(any());
	}

	@Test
	void createDeskStaffRejectsDisallowedDomain() {
		CreateDeskStaffRequest request = new CreateDeskStaffRequest(
				"External Staff", "staff@gmail.com", "TempPass123", 1L, null);

		assertThrows(RuleViolationException.class, () -> userService.createDeskStaff(99L, request));
		verify(userRepository, never()).save(any());
	}

	@Test
	void createDeskStaffRejectsUnknownDesk() {
		when(userRepository.existsByEmailIgnoreCase("staff@college.edu")).thenReturn(false);
		when(deskRepository.findById(999L)).thenReturn(Optional.empty());

		CreateDeskStaffRequest request = new CreateDeskStaffRequest(
				"Library Staff", "staff@college.edu", "TempPass123", 999L, null);

		assertThrows(NotFoundException.class, () -> userService.createDeskStaff(99L, request));
		verify(userRepository, never()).save(any());
	}

	@Test
	void createDeskStaffRejectsInactiveDesk() {
		Desk inactive = desk(2L, "Old desk", false);
		when(userRepository.existsByEmailIgnoreCase("staff@college.edu")).thenReturn(false);
		when(deskRepository.findById(2L)).thenReturn(Optional.of(inactive));

		CreateDeskStaffRequest request = new CreateDeskStaffRequest(
				"Library Staff", "staff@college.edu", "TempPass123", 2L, null);

		assertThrows(RuleViolationException.class, () -> userService.createDeskStaff(99L, request));
		verify(userRepository, never()).save(any());
	}
}
