package com.internship.management.internshipmanagementbackend.dto;

import java.time.LocalDate;

public record ApplicationDetailResponse(
    Long application_id,
    Long user_id,
    Long semester_id,
    String company_name,
    String company_tax_id,
    String supervisor_email,
    LocalDate start_date,
    LocalDate end_date,
    String status
) {
}
