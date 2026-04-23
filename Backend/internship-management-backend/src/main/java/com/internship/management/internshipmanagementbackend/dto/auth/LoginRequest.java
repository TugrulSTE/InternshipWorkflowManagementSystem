package com.internship.management.internshipmanagementbackend.dto.auth;

public record LoginRequest(
	String email,
	String password,
	String selectedRole,
	boolean rememberMe
) {
}
