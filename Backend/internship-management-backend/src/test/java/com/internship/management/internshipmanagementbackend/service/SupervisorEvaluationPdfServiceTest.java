package com.internship.management.internshipmanagementbackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.internship.management.internshipmanagementbackend.model.Assessment;
import com.internship.management.internshipmanagementbackend.model.Company_Evaluation;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.AssessmentRepository;

@ExtendWith(MockitoExtension.class)
class SupervisorEvaluationPdfServiceTest {

	@Mock
	private AssessmentRepository assessmentRepository;

	private SupervisorEvaluationPdfService supervisorEvaluationPdfService;

	@BeforeEach
	void setUp() {
		supervisorEvaluationPdfService = new SupervisorEvaluationPdfService(assessmentRepository);
	}

	@Test
	void generateForAssessmentReturnsPdfWithEvaluationDetails() {
		when(assessmentRepository.findById(42L)).thenReturn(Optional.of(assessment(true)));

		var pdf = supervisorEvaluationPdfService.generateForAssessment(42L);

		String pdfText = new String(pdf.content(), StandardCharsets.ISO_8859_1);
		assertThat(pdf.fileName()).isEqualTo("cagri-ornek-supervisor-report-11.pdf");
		assertThat(pdfText)
			.startsWith("%PDF-1.4")
			.contains("Supervisor Evaluation Report")
			.contains("Cagri Ornek")
			.contains("93 / 100")
			.contains("Strong performance.");
	}

	@Test
	void generateForAssessmentThrowsWhenEvaluationMissing() {
		when(assessmentRepository.findById(42L)).thenReturn(Optional.of(assessment(false)));

		assertThatThrownBy(() -> supervisorEvaluationPdfService.generateForAssessment(42L))
			.isInstanceOf(NoSuchElementException.class)
			.hasMessage("Supervisor evaluation not found for assessment.");
	}

	private Assessment assessment(boolean withEvaluation) {
		Student student = new Student();
		student.setFirstName("Jane");
		student.setLastName("Doe");
		student.setStudentNo("22000001");
		student.setDepartment("Computer Engineering");

		Internship_Application application = new Internship_Application();
		application.setApplicationId(11L);
		application.setStudent(student);
		application.setCompanyName("\u00c7a\u011fr\u0131 \u00d6rnek");
		application.setSupervisorEmail("mentor@example.com");
		application.setStartDate(LocalDate.of(2026, 7, 1));
		application.setEndDate(LocalDate.of(2026, 8, 1));

		if (withEvaluation) {
			Company_Evaluation evaluation = new Company_Evaluation();
			evaluation.setApplication(application);
			evaluation.setEngineerName("Company Engineer");
			evaluation.setEngineerProfession("Software Engineer");
			evaluation.setEngineerDepartment("Platform");
			evaluation.setSupervisorDepartment("Engineering");
			evaluation.setGrade(93);
			evaluation.setAbsentDays(1);
			evaluation.setCompanyComment("Strong performance.");
			evaluation.setDocumentStatus("COMPLETED");
			application.setCompanyEvaluation(evaluation);
		}

		Assessment assessment = new Assessment();
		assessment.setAssessmentId(42L);
		assessment.setApplication(application);
		return assessment;
	}
}
