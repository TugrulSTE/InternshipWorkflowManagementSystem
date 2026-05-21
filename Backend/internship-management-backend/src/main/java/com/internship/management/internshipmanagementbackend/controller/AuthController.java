package com.internship.management.internshipmanagementbackend.controller;

import java.time.Duration;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.dto.auth.ChangePasswordRequest;
import com.internship.management.internshipmanagementbackend.dto.auth.LoginRequest;
import com.internship.management.internshipmanagementbackend.security.AuthException;
import com.internship.management.internshipmanagementbackend.security.AuthenticatedUser;
import com.internship.management.internshipmanagementbackend.service.AuthService;
import com.internship.management.internshipmanagementbackend.service.RefreshTokenService;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private static final String REFRESH_COOKIE_NAME = "refresh_token";

	private final AuthService authService;
	private final RefreshTokenService refreshTokenService;
	private final boolean secureCookie;

	public AuthController(
		AuthService authService,
		RefreshTokenService refreshTokenService,
		@Value("${app.auth.secure-cookie:false}") boolean secureCookie
	) {
		this.authService = authService;
		this.refreshTokenService = refreshTokenService;
		this.secureCookie = secureCookie;
	}

	@PostMapping("/login")
	public ResponseEntity<?> login(@RequestBody LoginRequest request) {
		try {
			AuthService.AuthSession session = authService.login(request);
			return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, refreshCookie(session.refreshToken(), session.rememberMe()).toString())
				.body(session.response());
		} catch (AuthException exception) {
			return ResponseEntity.status(exception.getStatus()).body(Map.of("message", exception.getMessage()));
		}
	}

	@GetMapping("/me")
	public ResponseEntity<?> me(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser principal)) {
			return ResponseEntity.status(401).body(Map.of("message", "Authentication is required."));
		}

		try {
			return ResponseEntity.ok(authService.currentUser(principal));
		} catch (AuthException exception) {
			return ResponseEntity.status(exception.getStatus()).body(Map.of("message", exception.getMessage()));
		}
	}

	@PostMapping("/change-password")
	public ResponseEntity<?> changePassword(Authentication authentication, @RequestBody ChangePasswordRequest request) {
		if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser principal)) {
			return ResponseEntity.status(401).body(Map.of("message", "Authentication is required."));
		}

		try {
			authService.changePassword(principal, request);
			return ResponseEntity.ok(Map.of("message", "Password changed successfully."));
		} catch (AuthException exception) {
			return ResponseEntity.status(exception.getStatus()).body(Map.of("message", exception.getMessage()));
		}
	}

	@PostMapping("/refresh")
	public ResponseEntity<?> refresh(HttpServletRequest request) {
		try {
			AuthService.AuthSession session = authService.refresh(refreshTokenFrom(request).orElse(null));
			return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, refreshCookie(session.refreshToken(), session.rememberMe()).toString())
				.body(session.response());
		} catch (AuthException exception) {
			return ResponseEntity.status(exception.getStatus())
				.header(HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
				.body(Map.of("message", exception.getMessage()));
		}
	}

	@PostMapping("/logout")
	public ResponseEntity<?> logout(HttpServletRequest request) {
		refreshTokenFrom(request).ifPresent(refreshTokenService::revokeIfPresent);
		return ResponseEntity.ok()
			.header(HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
			.body(Map.of("message", "Logged out successfully."));
	}

	private Optional<String> refreshTokenFrom(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return Optional.empty();
		}
		return Arrays.stream(cookies)
			.filter(cookie -> REFRESH_COOKIE_NAME.equals(cookie.getName()))
			.map(Cookie::getValue)
			.findFirst();
	}

	private ResponseCookie refreshCookie(String refreshToken, boolean rememberMe) {
		ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(REFRESH_COOKIE_NAME, refreshToken)
			.httpOnly(true)
			.secure(secureCookie)
			.sameSite("Lax")
			.path("/");

		if (rememberMe) {
			builder.maxAge(refreshTokenService.rememberRefreshDuration());
		}

		return builder.build();
	}

	private ResponseCookie clearRefreshCookie() {
		return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
			.httpOnly(true)
			.secure(secureCookie)
			.sameSite("Lax")
			.path("/")
			.maxAge(Duration.ZERO)
			.build();
	}
}
