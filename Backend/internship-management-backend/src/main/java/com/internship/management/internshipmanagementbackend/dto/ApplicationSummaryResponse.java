package com.internship.management.internshipmanagementbackend.dto;

import java.time.LocalDate;

public record ApplicationSummaryResponse(
    Long application_id,
    String student_no,
    String company_name,
    LocalDate start_date,
    LocalDate end_date,
    String status
) {
    public ApplicationSummaryResponse(
        Long application_id,
        String company_name,
        LocalDate start_date,
        LocalDate end_date,
        String status
    ) {
        this(application_id, null, company_name, start_date, end_date, status);
    }
}
