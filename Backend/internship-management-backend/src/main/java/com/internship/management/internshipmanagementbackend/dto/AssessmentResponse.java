package com.internship.management.internshipmanagementbackend.dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssessmentResponse {
	private Long assessmentId;
	private Long applicationId;
	private String status; // PENDING_REVIEW, APPROVED, REJECTED
	private List<String> validationErrors;
	private Boolean isAutomaticallyValidated;
	private String coordinatorComment;
	private LocalDateTime createdAt;
	private LocalDateTime reviewedAt;

	private String companyName;
private Long studentId;
private String studentName; 
}

