package com.internship.management.internshipmanagementbackend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "internship_applications")
public class Internship_Application {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "application_id")
	private Long applicationId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", nullable = false)
	private Student student;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "semester_id", nullable = false)
	private Academic_Semester academicSemester;

	@Column(nullable = false, length = 20)
	private String status;

	@Column(name = "company_name", nullable = false, length = 100)
	private String companyName;

	@Column(name = "supervisor_email", length = 100)
	private String supervisorEmail;

	@Column(name = "report_pdf_url", length = 255)
	private String reportPdfUrl;

	@Column(name = "company_tax_id", length = 10)
	private String companyTaxId;

	@OneToOne(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
	private Company_Evaluation companyEvaluation;

	@OneToOne(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
	private Token_Auth tokenAuth;
}
