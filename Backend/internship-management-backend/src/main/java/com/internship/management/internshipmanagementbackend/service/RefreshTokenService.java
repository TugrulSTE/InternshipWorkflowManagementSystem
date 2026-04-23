package com.internship.management.internshipmanagementbackend.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.internship.management.internshipmanagementbackend.model.RefreshToken;
import com.internship.management.internshipmanagementbackend.model.User;
import com.internship.management.internshipmanagementbackend.repository.RefreshTokenRepository;
import com.internship.management.internshipmanagementbackend.security.AuthException;

@Service
public class RefreshTokenService {

	private final RefreshTokenRepository refreshTokenRepository;
	private final SecureRandom secureRandom = new SecureRandom();
	private final Duration sessionRefreshDuration;
	private final Duration rememberRefreshDuration;

	public RefreshTokenService(
		RefreshTokenRepository refreshTokenRepository,
		@Value("${app.auth.refresh-session-hours:8}") long sessionRefreshHours,
		@Value("${app.auth.refresh-remember-days:30}") long rememberRefreshDays
	) {
		this.refreshTokenRepository = refreshTokenRepository;
		this.sessionRefreshDuration = Duration.ofHours(sessionRefreshHours);
		this.rememberRefreshDuration = Duration.ofDays(rememberRefreshDays);
	}

	@Transactional
	public IssuedRefreshToken create(User user, boolean rememberMe) {
		String rawToken = generateRawToken();
		RefreshToken refreshToken = new RefreshToken();
		refreshToken.setUser(user);
		refreshToken.setTokenHash(hash(rawToken));
		refreshToken.setIssuedAt(Instant.now());
		refreshToken.setExpiresAt(refreshToken.getIssuedAt().plus(
			rememberMe ? rememberRefreshDuration : sessionRefreshDuration
		));
		refreshToken.setRememberMe(rememberMe);
		refreshTokenRepository.save(refreshToken);
		return new IssuedRefreshToken(rawToken, rememberMe);
	}

	@Transactional
	public RotatedRefreshToken rotate(String rawToken) {
		RefreshToken existing = findUsable(rawToken);
		existing.setRevokedAt(Instant.now());
		refreshTokenRepository.save(existing);

		IssuedRefreshToken issuedToken = create(existing.getUser(), existing.isRememberMe());
		return new RotatedRefreshToken(existing.getUser(), issuedToken.rawToken(), issuedToken.rememberMe());
	}

	@Transactional
	public void revokeIfPresent(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			return;
		}

		refreshTokenRepository.findByTokenHash(hash(rawToken)).ifPresent(token -> {
			if (!token.isRevoked()) {
				token.setRevokedAt(Instant.now());
				refreshTokenRepository.save(token);
			}
		});
	}

	public Duration rememberRefreshDuration() {
		return rememberRefreshDuration;
	}

	private RefreshToken findUsable(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "Refresh token is missing.");
		}

		Optional<RefreshToken> token = refreshTokenRepository.findByTokenHash(hash(rawToken));
		RefreshToken refreshToken = token.orElseThrow(
			() -> new AuthException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid.")
		);

		if (refreshToken.isRevoked() || refreshToken.getExpiresAt().isBefore(Instant.now())) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "Refresh token is expired or revoked.");
		}
		return refreshToken;
	}

	private String generateRawToken() {
		byte[] bytes = new byte[32];
		secureRandom.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private String hash(String rawToken) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
			return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
		} catch (Exception exception) {
			throw new IllegalStateException("Failed to hash refresh token.", exception);
		}
	}

	public record IssuedRefreshToken(String rawToken, boolean rememberMe) {
	}

	public record RotatedRefreshToken(User user, String rawToken, boolean rememberMe) {
	}
}
