package com.internship.management.internshipmanagementbackend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.internship.management.internshipmanagementbackend.dto.auth.LoginRequest;
import com.internship.management.internshipmanagementbackend.dto.auth.CurrentUserResponse;
import com.internship.management.internshipmanagementbackend.model.Admin;
import com.internship.management.internshipmanagementbackend.model.Coordinator;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.model.User;
import com.internship.management.internshipmanagementbackend.model.UserRole;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;
import com.internship.management.internshipmanagementbackend.security.AuthException;
import com.internship.management.internshipmanagementbackend.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

	@Mock
	private JwtService jwtService;

	@Mock
	private RefreshTokenService refreshTokenService;

	@InjectMocks
	private AuthService authService;

	private Student testStudent;

	@BeforeEach
	void setUp() {
		testStudent = new Student();
		testStudent.setUserId(1L);
		testStudent.setEmail("student@cs.hacettepe.edu.tr");
		testStudent.setFirstName("John");
		testStudent.setLastName("Doe");
		testStudent.setPassword("encoded_password");
		testStudent.setActive(true);
		testStudent.setEligibleForInternship(true);
		testStudent.setRole(UserRole.STUDENT);
	}

	@Test
	void resolveRoleReturnsStudentRole() {
		UserRole role = authService.resolveRole(testStudent);
		assertEquals(UserRole.STUDENT, role);
	}

	@Test
	void resolveRoleReturnsCoordinatorRole() {
		Coordinator coordinator = new Coordinator();
		coordinator.setUserId(2L);
		coordinator.setRole(UserRole.COORDINATOR);

		UserRole role = authService.resolveRole(coordinator);
		assertEquals(UserRole.COORDINATOR, role);
	}

	@Test
	void resolveRoleReturnsAdminRole() {
		Admin admin = new Admin();
		admin.setUserId(3L);
		admin.setRole(UserRole.ADMIN);

		UserRole role = authService.resolveRole(admin);
		assertEquals(UserRole.ADMIN, role);
	}

	@Test
	void resolveRoleInfersFromInstanceType() {
		Student student = new Student();
		student.setRole(null);

		UserRole role = authService.resolveRole(student);
		assertEquals(UserRole.STUDENT, role);
	}

	@Test
	void loginThrowsExceptionForInvalidEmailDomain() {
		LoginRequest request = new LoginRequest("user@example.com", "password", "STUDENT", false);

		AuthException exception = assertThrows(
			AuthException.class,
			() -> authService.login(request)
		);
		assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
	}

	@Test
	void loginThrowsExceptionForInactiveUser() {
		Student inactiveStudent = new Student();
		inactiveStudent.setUserId(1L);
		inactiveStudent.setEmail("student@cs.hacettepe.edu.tr");
		inactiveStudent.setPassword("encoded_password");
		inactiveStudent.setActive(false);
		inactiveStudent.setEligibleForInternship(true);
		inactiveStudent.setRole(UserRole.STUDENT);

		LoginRequest request = new LoginRequest("student@cs.hacettepe.edu.tr", "password", "STUDENT", false);

		when(userRepository.findByEmailIgnoreCase("student@cs.hacettepe.edu.tr"))
			.thenReturn(Optional.of(inactiveStudent));
		when(passwordEncoder.matches("password", "encoded_password")).thenReturn(true);

		AuthException exception = assertThrows(AuthException.class, () -> authService.login(request));
		assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
	}
}


