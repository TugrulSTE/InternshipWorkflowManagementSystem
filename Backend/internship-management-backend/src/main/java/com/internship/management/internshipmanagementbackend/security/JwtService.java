package com.internship.management.internshipmanagementbackend.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.internship.management.internshipmanagementbackend.model.User;
import com.internship.management.internshipmanagementbackend.model.UserRole;

@Service
public class JwtService {

	private static final String HMAC_ALGORITHM = "HmacSHA256";

	private final byte[] secret;
	private final Duration accessTokenDuration;

	public JwtService(
		@Value("${app.auth.jwt-secret}") String jwtSecret,
		@Value("${app.auth.access-token-minutes:15}") long accessTokenMinutes
	) {
		this.secret = jwtSecret.getBytes(StandardCharsets.UTF_8);
		this.accessTokenDuration = Duration.ofMinutes(accessTokenMinutes);
	}

	public IssuedAccessToken createAccessToken(User user, UserRole role) {
		Instant issuedAt = Instant.now();
		Instant expiresAt = issuedAt.plus(accessTokenDuration);

		String header = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
		String payload = "{"
			+ "\"sub\":\"" + escapeJson(user.getUserId().toString()) + "\","
			+ "\"email\":\"" + escapeJson(user.getEmail()) + "\","
			+ "\"role\":\"" + role.name() + "\","
			+ "\"iat\":" + issuedAt.getEpochSecond() + ","
			+ "\"exp\":" + expiresAt.getEpochSecond()
			+ "}";

		String signingInput = base64Url(header.getBytes(StandardCharsets.UTF_8))
			+ "."
			+ base64Url(payload.getBytes(StandardCharsets.UTF_8));
		String signature = base64Url(hmac(signingInput));
		return new IssuedAccessToken(signingInput + "." + signature, expiresAt);
	}

	public Optional<JwtClaims> validate(String token) {
		try {
			String[] parts = token.split("\\.");
			if (parts.length != 3) {
				return Optional.empty();
			}

			String signingInput = parts[0] + "." + parts[1];
			byte[] expectedSignature = hmac(signingInput);
			byte[] actualSignature = Base64.getUrlDecoder().decode(parts[2]);
			if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
				return Optional.empty();
			}

			byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
			String payload = new String(payloadBytes, StandardCharsets.UTF_8);

			long expiresAt = longClaim(payload, "exp");
			if (Instant.ofEpochSecond(expiresAt).isBefore(Instant.now())) {
				return Optional.empty();
			}

			Long userId = Long.valueOf(stringClaim(payload, "sub"));
			String email = stringClaim(payload, "email");
			UserRole role = UserRole.valueOf(stringClaim(payload, "role"));
			return Optional.of(new JwtClaims(userId, email, role));
		} catch (RuntimeException exception) {
			return Optional.empty();
		}
	}

	private String base64Url(byte[] bytes) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private byte[] hmac(String value) {
		try {
			Mac mac = Mac.getInstance(HMAC_ALGORITHM);
			mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
			return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
		} catch (Exception exception) {
			throw new IllegalStateException("Failed to sign JWT.", exception);
		}
	}

	private String stringClaim(String payload, String claimName) {
		Matcher matcher = Pattern.compile("\"" + claimName + "\"\\s*:\\s*\"([^\"]*)\"").matcher(payload);
		if (!matcher.find()) {
			throw new IllegalArgumentException("Missing JWT claim: " + claimName);
		}
		return unescapeJson(matcher.group(1));
	}

	private long longClaim(String payload, String claimName) {
		Matcher matcher = Pattern.compile("\"" + claimName + "\"\\s*:\\s*(\\d+)").matcher(payload);
		if (!matcher.find()) {
			throw new IllegalArgumentException("Missing JWT claim: " + claimName);
		}
		return Long.parseLong(matcher.group(1));
	}

	private String escapeJson(String value) {
		return value.replace("\\", "\\\\").replace("\"", "\\\"");
	}

	private String unescapeJson(String value) {
		return value.replace("\\\"", "\"").replace("\\\\", "\\");
	}

	public record IssuedAccessToken(String token, Instant expiresAt) {
	}

	public record JwtClaims(Long userId, String email, UserRole role) {
	}
}
