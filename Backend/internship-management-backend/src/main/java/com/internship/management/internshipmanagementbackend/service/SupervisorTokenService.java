package com.internship.management.internshipmanagementbackend.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.internship.management.internshipmanagementbackend.dto.SupervisorTokenVerificationResponse;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.model.Token_Auth;
import com.internship.management.internshipmanagementbackend.repository.TokenAuthRepository;
import com.internship.management.internshipmanagementbackend.security.AuthException;

@Service
public class SupervisorTokenService {

	private static final Logger logger = LoggerFactory.getLogger(SupervisorTokenService.class);

	private final TokenAuthRepository tokenAuthRepository;
	private final SecureRandom secureRandom = new SecureRandom();
	private final Duration tokenDuration;
	private final String frontendBaseUrl;

	public SupervisorTokenService(
		TokenAuthRepository tokenAuthRepository,
		@Value("${app.supervisor.token-valid-hours:168}") long tokenValidHours,
		@Value("${app.frontend.base-url:http://localhost:4200}") String frontendBaseUrl
	) {
		this.tokenAuthRepository = tokenAuthRepository;
		this.tokenDuration = Duration.ofHours(tokenValidHours);
		this.frontendBaseUrl = frontendBaseUrl;
	}

	@Transactional
	public IssuedSupervisorToken issueToken(Internship_Application application) {
		String rawToken = generateRawToken();
		String verificationCode = generateVerificationCode();
		Instant issuedAt = Instant.now();
		Instant expiresAt = issuedAt.plus(tokenDuration);

		Token_Auth tokenAuth = tokenAuthRepository.findByApplicationApplicationId(application.getApplicationId())
			.orElseGet(Token_Auth::new);
		tokenAuth.setApplication(application);
		tokenAuth.setTokenHash(hash(rawToken));
		tokenAuth.setIssuedAt(issuedAt);
		tokenAuth.setExpiresAt(expiresAt);
		tokenAuth.setUsed(false);
		tokenAuth.setOtpCode(verificationCode);

		Token_Auth savedToken = tokenAuthRepository.save(tokenAuth);
		application.setTokenAuth(savedToken);

		String supervisorLink = buildSupervisorLink(rawToken);
		logger.info(
			"Dev supervisor link for application {}: {} (verification code: {})",
			application.getApplicationId(),
			supervisorLink,
			verificationCode
		);

		return new IssuedSupervisorToken(rawToken, supervisorLink, expiresAt, verificationCode);
	}

	@Transactional(readOnly = true)
	public SupervisorTokenVerificationResponse verifyToken(String rawToken) {
		if (!StringUtils.hasText(rawToken)) {
			throw new IllegalArgumentException("token is required.");
		}

		Token_Auth tokenAuth = tokenAuthRepository.findByTokenHash(hash(rawToken.trim()))
			.orElseThrow(() -> new AuthException(HttpStatus.UNAUTHORIZED, "Supervisor token is invalid."));

		if (tokenAuth.isUsed()) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "Supervisor token has already been used.");
		}
		if (tokenAuth.getExpiresAt() == null || tokenAuth.getExpiresAt().isBefore(Instant.now())) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "Supervisor token is expired.");
		}

		Internship_Application application = tokenAuth.getApplication();
		Student student = application.getStudent();
		return new SupervisorTokenVerificationResponse(
			application.getApplicationId(),
			student.getFirstName() + " " + student.getLastName(),
			student.getStudentNo(),
			student.getDepartment(),
			application.getCompanyName(),
			application.getSupervisorEmail(),
			application.getStartDate(),
			application.getEndDate(),
			application.getStatus(),
			tokenAuth.getExpiresAt()
		);
	}

	private String buildSupervisorLink(String rawToken) {
		String baseUrl = frontendBaseUrl == null ? "http://localhost:4200" : frontendBaseUrl.replaceAll("/+$", "");
		return baseUrl + "/supervisor/verify-token?token=" + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
	}

	private String generateRawToken() {
		byte[] bytes = new byte[32];
		secureRandom.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private String generateVerificationCode() {
		return String.format("%06d", secureRandom.nextInt(1_000_000));
	}

	private String hash(String rawToken) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
			return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
		} catch (Exception exception) {
			throw new IllegalStateException("Failed to hash supervisor token.", exception);
		}
	}

	public record IssuedSupervisorToken(
		String rawToken,
		String supervisorLink,
		Instant expiresAt,
		String verificationCode
	) {
	}
}
