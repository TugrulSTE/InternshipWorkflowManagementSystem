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

import com.internship.management.internshipmanagementbackend.dto.SupervisorCodeRequestResponse;
import com.internship.management.internshipmanagementbackend.dto.SupervisorCodeVerificationResponse;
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
	private final Duration codeDuration;
	private final Duration accessTokenDuration;
	private final String frontendBaseUrl;

	public SupervisorTokenService(
		TokenAuthRepository tokenAuthRepository,
		@Value("${app.supervisor.token-valid-hours:168}") long tokenValidHours,
		@Value("${app.supervisor.code-valid-minutes:10}") long codeValidMinutes,
		@Value("${app.supervisor.access-token-minutes:30}") long accessTokenMinutes,
		@Value("${app.frontend.base-url:http://localhost:4200}") String frontendBaseUrl
	) {
		this.tokenAuthRepository = tokenAuthRepository;
		this.tokenDuration = Duration.ofHours(tokenValidHours);
		this.codeDuration = Duration.ofMinutes(codeValidMinutes);
		this.accessTokenDuration = Duration.ofMinutes(accessTokenMinutes);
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
		tokenAuth.setOtpExpiresAt(issuedAt.plus(codeDuration));
		tokenAuth.setVerifiedAt(null);
		tokenAuth.setSupervisorAccessTokenHash(null);
		tokenAuth.setSupervisorAccessTokenExpiresAt(null);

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
		Token_Auth tokenAuth = findUsableToken(rawToken);

		return toVerificationResponse(tokenAuth);
	}

	@Transactional
	public SupervisorCodeRequestResponse requestCode(String rawToken) {
		Token_Auth tokenAuth = findUsableToken(rawToken);
		String verificationCode = generateVerificationCode();
		Instant expiresAt = Instant.now().plus(codeDuration);

		tokenAuth.setOtpCode(verificationCode);
		tokenAuth.setOtpExpiresAt(expiresAt);
		tokenAuthRepository.save(tokenAuth);

		Internship_Application application = tokenAuth.getApplication();
		logger.info(
			"Dev supervisor verification code for application {}: {}",
			application.getApplicationId(),
			verificationCode
		);

		return new SupervisorCodeRequestResponse(
			application.getSupervisorEmail(),
			expiresAt,
			verificationCode
		);
	}

	@Transactional
	public SupervisorCodeVerificationResponse verifyCode(String rawToken, String verificationCode) {
		Token_Auth tokenAuth = findUsableToken(rawToken);
		if (!StringUtils.hasText(verificationCode)) {
			throw new IllegalArgumentException("verification_code is required.");
		}
		if (tokenAuth.getOtpExpiresAt() == null || tokenAuth.getOtpExpiresAt().isBefore(Instant.now())) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "Verification code is expired.");
		}
		if (!verificationCode.trim().equals(tokenAuth.getOtpCode())) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "Verification code is invalid.");
		}

		String rawAccessToken = generateRawToken();
		Instant accessTokenExpiresAt = Instant.now().plus(accessTokenDuration);
		tokenAuth.setVerifiedAt(Instant.now());
		tokenAuth.setSupervisorAccessTokenHash(hash(rawAccessToken));
		tokenAuth.setSupervisorAccessTokenExpiresAt(accessTokenExpiresAt);
		tokenAuthRepository.save(tokenAuth);

		return new SupervisorCodeVerificationResponse(
			rawAccessToken,
			accessTokenExpiresAt,
			toVerificationResponse(tokenAuth)
		);
	}

	@Transactional(readOnly = true)
	public Internship_Application findVerifiedAccess(String rawAccessToken) {
		if (!StringUtils.hasText(rawAccessToken)) {
			throw new IllegalArgumentException("supervisor_access_token is required.");
		}

		Token_Auth tokenAuth = tokenAuthRepository.findBySupervisorAccessTokenHash(hash(rawAccessToken.trim()))
			.orElseThrow(() -> new AuthException(HttpStatus.UNAUTHORIZED, "Supervisor access token is invalid."));

		if (tokenAuth.getVerifiedAt() == null) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "Supervisor access is not verified.");
		}
		if (tokenAuth.getSupervisorAccessTokenExpiresAt() == null
			|| tokenAuth.getSupervisorAccessTokenExpiresAt().isBefore(Instant.now())) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "Supervisor access token is expired.");
		}
		if (tokenAuth.isUsed()) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "Supervisor token has already been used.");
		}
		return tokenAuth.getApplication();
	}

	private Token_Auth findUsableToken(String rawToken) {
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
		return tokenAuth;
	}

	private SupervisorTokenVerificationResponse toVerificationResponse(Token_Auth tokenAuth) {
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
