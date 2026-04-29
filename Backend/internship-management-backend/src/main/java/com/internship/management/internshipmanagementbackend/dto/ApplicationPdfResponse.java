package com.internship.management.internshipmanagementbackend.dto;

public record ApplicationPdfResponse(
    byte[] content,
    String fileName,
    String contentType
) {
}
