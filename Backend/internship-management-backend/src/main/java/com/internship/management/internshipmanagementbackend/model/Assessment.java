package com.internship.management.internshipmanagementbackend.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "assessments")
public class Assessment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "assessment_id")
	private Long assessmentId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "application_id", nullable = false)
	private Internship_Application application;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "coordinator_id")
	private Coordinator coordinator;

	@Column(nullable = false, length = 20)
	private String status; // PENDING_REVIEW, APPROVED, REJECTED

	@Column(name = "working_days")
	private Integer workingDays;

	@Column(name = "attendance_percentage")
	private Double attendancePercentage;

	@ElementCollection(fetch = FetchType.EAGER)
	@Column(name = "validation_errors")
	private List<String> validationErrors = new ArrayList<>();

	@Column(name = "coordinator_comment", length = 1000)
	private String coordinatorComment;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "reviewed_at")
	private LocalDateTime reviewedAt;

	@Column(name = "is_automatically_validated", nullable = false)
	private Boolean isAutomaticallyValidated = false;
}

