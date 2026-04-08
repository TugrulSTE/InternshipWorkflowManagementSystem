package com.internship.management.internshipmanagementbackend.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ApplicationRequest {

    private Long user_id;

    private Long semester_id;

    private String company_name;

    private String company_tax_id;

    private String supervisor_email;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate start_date;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate end_date;

    private Double attendance_percentage;

    private MultipartFile report_pdf;
}
