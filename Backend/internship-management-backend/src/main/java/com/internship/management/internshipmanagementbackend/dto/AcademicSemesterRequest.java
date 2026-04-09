package com.internship.management.internshipmanagementbackend.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AcademicSemesterRequest {

	private String term_name;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate start_date;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate end_date;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate deadline;

	private Boolean active;
}
