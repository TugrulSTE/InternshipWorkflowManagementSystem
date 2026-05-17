package com.internship.management.internshipmanagementbackend.dto;

public record SupervisorCodeVerificationRequest(
	String token,
	String verification_code
) {
}
