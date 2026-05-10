package com.internship.management.internshipmanagementbackend.model;

import java.time.LocalDate;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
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

	@Column(nullable = false, length = 50)
	private String status;

	@Column(name = "company_name", nullable = false, length = 100)
	private String companyName;

	@Column(name = "company_tax_id", nullable = false, length = 10)
	private String companyTaxId;

	@Column(name = "supervisor_email", nullable = false, length = 100)
	private String supervisorEmail;

	@Column(name = "start_date", nullable = false)
	private LocalDate startDate;

	@Column(name = "end_date", nullable = false)
	private LocalDate endDate;

	@Lob
	@Column(name = "report_pdf", nullable = false, columnDefinition = "LONGBLOB")
	private byte[] reportPdf;

	@Column(name = "report_pdf_file_name", nullable = false, length = 255)
	private String reportPdfFileName;

	@Column(name = "report_pdf_content_type", nullable = false, length = 100)
	private String reportPdfContentType;

	@OneToOne(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
	private Company_Evaluation companyEvaluation;

	@OneToOne(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
	private Token_Auth tokenAuth;

	@Column(name = "attendance_percentage", nullable = false)
	private Double attendancePercentage = 100.0;

	@PrePersist
	void prePersist() {
		if (status == null || status.isBlank()) {
			status = "Pending Review";
		}
	}
}
