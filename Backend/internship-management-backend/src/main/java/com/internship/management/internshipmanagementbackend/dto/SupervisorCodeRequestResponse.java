package com.internship.management.internshipmanagementbackend.dto;

import java.time.Instant;

public record SupervisorCodeRequestResponse(
	String supervisor_email,
	Instant code_expires_at,
	String dev_verification_code
) {
}
