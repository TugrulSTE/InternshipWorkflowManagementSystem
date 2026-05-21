package com.internship.management.internshipmanagementbackend.service;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.internship.management.internshipmanagementbackend.dto.auth.ChangePasswordRequest;
import com.internship.management.internshipmanagementbackend.dto.auth.CurrentUserResponse;
import com.internship.management.internshipmanagementbackend.dto.auth.LoginRequest;
import com.internship.management.internshipmanagementbackend.dto.auth.LoginResponse;
import com.internship.management.internshipmanagementbackend.model.Admin;
import com.internship.management.internshipmanagementbackend.model.Coordinator;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.model.User;
import com.internship.management.internshipmanagementbackend.model.UserRole;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;
import com.internship.management.internshipmanagementbackend.security.AuthException;
import com.internship.management.internshipmanagementbackend.security.AuthenticatedUser;
import com.internship.management.internshipmanagementbackend.security.JwtService;

@Service
public class AuthService {

	private static final String ALLOWED_EMAIL_DOMAIN = "@cs.hacettepe.edu.tr";
	private static final String INVALID_CREDENTIALS = "Invalid email or password.";

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final RefreshTokenService refreshTokenService;

	public AuthService(
		UserRepository userRepository,
		PasswordEncoder passwordEncoder,
		JwtService jwtService,
		RefreshTokenService refreshTokenService
	) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.refreshTokenService = refreshTokenService;
	}

	@Transactional
	public AuthSession login(LoginRequest request) {
		String email = normalizeEmail(request.email());
		if (!email.endsWith(ALLOWED_EMAIL_DOMAIN)) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
		}

		User user = userRepository.findByEmailIgnoreCase(email)
			.orElseThrow(() -> new AuthException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS));

		if (!passwordEncoder.matches(request.password() == null ? "" : request.password(), user.getPassword())) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
		}

		UserRole actualRole = resolveRole(user);
		UserRole selectedRole = parseSelectedRole(request.selectedRole());
		if (actualRole != selectedRole) {
			throw new AuthException(HttpStatus.FORBIDDEN, "Selected role does not match this account.");
		}

		enforceLoginPolicy(user);
		return issueSession(user, actualRole, request.rememberMe());
	}

	@Transactional
	public AuthSession refresh(String rawRefreshToken) {
		RefreshTokenService.RotatedRefreshToken rotatedToken = refreshTokenService.rotate(rawRefreshToken);
		User user = userRepository.findById(rotatedToken.user().getUserId())
			.orElseThrow(() -> new AuthException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found."));
		UserRole role = resolveRole(user);
		enforceLoginPolicy(user);
		return issueSession(user, role, rotatedToken.rememberMe(), rotatedToken.rawToken());
	}

	@Transactional(readOnly = true)
	public CurrentUserResponse currentUser(AuthenticatedUser principal) {
		User user = userRepository.findById(principal.userId())
			.orElseThrow(() -> new AuthException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found."));
		UserRole role = resolveRole(user);
		enforceLoginPolicy(user);
		return CurrentUserResponse.from(user, role);
	}

	@Transactional
	public void changePassword(AuthenticatedUser principal, ChangePasswordRequest request) {
		User user = userRepository.findById(principal.userId())
			.orElseThrow(() -> new AuthException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found."));

		if (!passwordEncoder.matches(request.currentPassword() == null ? "" : request.currentPassword(), user.getPassword())) {
			throw new AuthException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
		}

		if (request.newPassword() == null || request.newPassword().length() < 8) {
			throw new AuthException(HttpStatus.BAD_REQUEST, "New password must be at least 8 characters long.");
		}

		user.setPassword(passwordEncoder.encode(request.newPassword()));
		userRepository.save(user);
	}

	private AuthSession issueSession(User user, UserRole role, boolean rememberMe) {
		RefreshTokenService.IssuedRefreshToken refreshToken = refreshTokenService.create(user, rememberMe);
		return issueSession(user, role, refreshToken.rememberMe(), refreshToken.rawToken());
	}

	private AuthSession issueSession(User user, UserRole role, boolean rememberMe, String rawRefreshToken) {
		JwtService.IssuedAccessToken accessToken = jwtService.createAccessToken(user, role);
		LoginResponse response = new LoginResponse(
			accessToken.token(),
			accessToken.expiresAt(),
			CurrentUserResponse.from(user, role)
		);
		return new AuthSession(response, rawRefreshToken, rememberMe);
	}

	private String normalizeEmail(String email) {
		if (email == null || email.isBlank()) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
		}
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private UserRole parseSelectedRole(String selectedRole) {
		try {
			return UserRole.valueOf((selectedRole == null ? "" : selectedRole).trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new AuthException(HttpStatus.BAD_REQUEST, "Selected role is invalid.");
		}
	}

	private void enforceLoginPolicy(User user) {
		if (!user.isActive()) {
			throw new AuthException(HttpStatus.FORBIDDEN, "Account is inactive.");
		}
		if (user instanceof Student student && !student.isEligibleForInternship()) {
			throw new AuthException(HttpStatus.FORBIDDEN, "Student is not eligible for internship login.");
		}
	}

	public UserRole resolveRole(User user) {
		if (user.getRole() != null) {
			return user.getRole();
		}
		if (user instanceof Student) {
			return UserRole.STUDENT;
		}
		if (user instanceof Coordinator) {
			return UserRole.COORDINATOR;
		}
		if (user instanceof Admin) {
			return UserRole.ADMIN;
		}
		throw new AuthException(HttpStatus.FORBIDDEN, "Account role is not supported.");
	}

	public record AuthSession(LoginResponse response, String refreshToken, boolean rememberMe) {
	}
}
