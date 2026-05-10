package com.internship.management.internshipmanagementbackend.dto;

import java.util.List;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class StudentImportResponse {
	private final int totalRows;
	private final int createdCount;
	private final int updatedCount;
	private final int failedCount;
	private final List<StudentImportRowError> errors;
}


