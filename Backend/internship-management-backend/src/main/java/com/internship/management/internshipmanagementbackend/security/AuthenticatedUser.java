package com.internship.management.internshipmanagementbackend.security;

import com.internship.management.internshipmanagementbackend.model.UserRole;

public record AuthenticatedUser(
	Long userId,
	String email,
	UserRole role
) {
}
