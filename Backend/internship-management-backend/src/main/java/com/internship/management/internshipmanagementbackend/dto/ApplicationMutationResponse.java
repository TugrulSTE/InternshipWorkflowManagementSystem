package com.internship.management.internshipmanagementbackend.dto;

public record ApplicationMutationResponse(
    Long application_id,
    String status,
    String message
) {
}
