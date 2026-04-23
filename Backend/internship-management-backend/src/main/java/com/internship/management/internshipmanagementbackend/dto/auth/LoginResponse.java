package com.internship.management.internshipmanagementbackend.dto.auth;

import java.time.Instant;

public record LoginResponse(
	String accessToken,
	Instant expiresAt,
	CurrentUserResponse user
) {
}
