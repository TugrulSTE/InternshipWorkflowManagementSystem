package com.internship.management.internshipmanagementbackend.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class StudentImportRowError {
    private final int rowNumber;
    private final String message;
}

