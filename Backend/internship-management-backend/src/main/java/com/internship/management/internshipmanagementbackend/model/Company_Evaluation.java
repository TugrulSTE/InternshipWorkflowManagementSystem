package com.internship.management.internshipmanagementbackend.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "company_evaluations")
public class Company_Evaluation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "evaluation_id")
	private Long evaluationId;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "application_id", nullable = false, unique = true)
	private Internship_Application application;

	@Column(nullable = false)
	private Integer grade;

	@Column(name = "absent_days", nullable = false)
	private Integer absentDays;

	@Column(name = "supervisor_department", length = 50)
	private String supervisorDepartment;

	@Column(name = "engineer_name", length = 100)
	private String engineerName;

	@Column(name = "engineer_profession", length = 100)
	private String engineerProfession;

	@Column(name = "engineer_department", length = 100)
	private String engineerDepartment;

	@Column(name = "company_comment", length = 2000)
	private String companyComment;

	@Column(name = "document_status", length = 30)
	private String documentStatus = "DRAFT";

	@Column(name = "draft_saved_at")
	private Instant draftSavedAt;
}
