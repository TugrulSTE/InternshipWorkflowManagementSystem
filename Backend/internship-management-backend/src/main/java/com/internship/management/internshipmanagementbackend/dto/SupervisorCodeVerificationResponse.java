package com.internship.management.internshipmanagementbackend.dto;

import java.time.Instant;

public record SupervisorCodeVerificationResponse(
	String supervisor_access_token,
	Instant access_token_expires_at,
	SupervisorTokenVerificationResponse internship
) {
}
