package com.internship.management.internshipmanagementbackend.dto.auth;

public record ChangePasswordRequest(
    String currentPassword,
    String newPassword
) {
}
