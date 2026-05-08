package com.internship.management.internshipmanagementbackend.dto;

import java.time.LocalDate;

public record ApplicationSummaryResponse(
    Long application_id,
    String company_name,
    LocalDate start_date,
    LocalDate end_date,
    String status
) {
}
