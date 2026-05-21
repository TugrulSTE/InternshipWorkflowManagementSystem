package com.internship.management.internshipmanagementbackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.internship.management.internshipmanagementbackend.dto.SupervisorDocumentDraftRequest;
import com.internship.management.internshipmanagementbackend.model.Academic_Semester;
import com.internship.management.internshipmanagementbackend.model.Company_Evaluation;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.CompanyEvaluationRepository;

@ExtendWith(MockitoExtension.class)
class SupervisorDocumentServiceTest {

	@Mock
	private CompanyEvaluationRepository companyEvaluationRepository;

	@Mock
	private SupervisorTokenService supervisorTokenService;

	private SupervisorDocumentService supervisorDocumentService;

	@BeforeEach
	void setUp() {
		supervisorDocumentService = new SupervisorDocumentService(
			companyEvaluationRepository,
			supervisorTokenService
		);
	}

	@Test
	void getDraftReturnsEmptyDraftForValidAccessWhenNoEvaluationExists() {
		Internship_Application application = application();
		when(supervisorTokenService.findVerifiedAccess("access-token")).thenReturn(application);
		when(companyEvaluationRepository.findByApplicationApplicationId(11L)).thenReturn(Optional.empty());

		var response = supervisorDocumentService.getDraft("access-token");

		assertThat(response.application_id()).isEqualTo(11L);
		assertThat(response.student_name()).isEqualTo("Jane Doe");
		assertThat(response.company_name()).isEqualTo("Example Company");
		assertThat(response.document_status()).isEqualTo("NOT_STARTED");
		assertThat(response.grade()).isNull();
	}

	@Test
	void saveDraftCreatesCompanyEvaluationWhenAbsent() {
		Internship_Application application = application();
		ArgumentCaptor<Company_Evaluation> captor = ArgumentCaptor.forClass(Company_Evaluation.class);
		when(supervisorTokenService.findVerifiedAccess("access-token")).thenReturn(application);
		when(companyEvaluationRepository.findByApplicationApplicationId(11L)).thenReturn(Optional.empty());
		when(companyEvaluationRepository.save(any(Company_Evaluation.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var response = supervisorDocumentService.saveDraft(request());

		verify(companyEvaluationRepository).save(captor.capture());
		Company_Evaluation saved = captor.getValue();
		assertThat(saved.getApplication()).isSameAs(application);
		assertThat(saved.getEngineerName()).isEqualTo("Engineer Mentor");
		assertThat(saved.getEngineerProfession()).isEqualTo("Software Engineer");
		assertThat(saved.getEngineerDepartment()).isEqualTo("Platform");
		assertThat(saved.getSupervisorDepartment()).isEqualTo("Engineering");
		assertThat(saved.getGrade()).isEqualTo(92);
		assertThat(saved.getAbsentDays()).isZero();
		assertThat(saved.getCompanyComment()).isEqualTo("Strong internship performance.");
		assertThat(saved.getDocumentStatus()).isEqualTo("DRAFT");
		assertThat(saved.getDraftSavedAt()).isNotNull();
		assertThat(response.document_status()).isEqualTo("DRAFT");
		assertThat(response.grade()).isEqualTo(92);
	}

	@Test
	void saveDraftUpdatesExistingCompanyEvaluation() {
		Internship_Application application = application();
		Company_Evaluation existing = new Company_Evaluation();
		existing.setApplication(application);
		existing.setGrade(70);
		existing.setAbsentDays(2);
		when(supervisorTokenService.findVerifiedAccess("access-token")).thenReturn(application);
		when(companyEvaluationRepository.findByApplicationApplicationId(11L)).thenReturn(Optional.of(existing));
		when(companyEvaluationRepository.save(any(Company_Evaluation.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var response = supervisorDocumentService.saveDraft(request());

		assertThat(response.grade()).isEqualTo(92);
		assertThat(response.absent_days()).isZero();
		assertThat(existing.getDocumentStatus()).isEqualTo("DRAFT");
		assertThat(existing.getDraftSavedAt()).isNotNull();
	}

	@Test
	void completeDocumentSavesCompletedStatus() {
		Internship_Application application = application();
		ArgumentCaptor<Company_Evaluation> captor = ArgumentCaptor.forClass(Company_Evaluation.class);
		when(supervisorTokenService.findVerifiedAccess("access-token")).thenReturn(application);
		when(companyEvaluationRepository.findByApplicationApplicationId(11L)).thenReturn(Optional.empty());
		when(companyEvaluationRepository.save(any(Company_Evaluation.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var response = supervisorDocumentService.completeDocument(request());

		verify(companyEvaluationRepository).save(captor.capture());
		assertThat(captor.getValue().getDocumentStatus()).isEqualTo("COMPLETED");
		assertThat(response.document_status()).isEqualTo("COMPLETED");
		assertThat(response.grade()).isEqualTo(92);
	}

	@Test
	void saveDraftRejectsInvalidDraftPayload() {
		SupervisorDocumentDraftRequest missingEngineer = new SupervisorDocumentDraftRequest(
			"access-token",
			" ",
			"Software Engineer",
			"Platform",
			"Engineering",
			92,
			0,
			"Strong internship performance."
		);

		assertThatThrownBy(() -> supervisorDocumentService.saveDraft(missingEngineer))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage("engineer_name is required.");

		SupervisorDocumentDraftRequest invalidGrade = new SupervisorDocumentDraftRequest(
			"access-token",
			"Engineer Mentor",
			"Software Engineer",
			"Platform",
			"Engineering",
			101,
			0,
			"Strong internship performance."
		);

		assertThatThrownBy(() -> supervisorDocumentService.saveDraft(invalidGrade))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage("grade must be between 0 and 100.");
	}

	private SupervisorDocumentDraftRequest request() {
		return new SupervisorDocumentDraftRequest(
			"access-token",
			" Engineer Mentor ",
			"Software Engineer",
			"Platform",
			"Engineering",
			92,
			0,
			"Strong internship performance."
		);
	}

	private Internship_Application application() {
		Student student = new Student();
		student.setUserId(7L);
		student.setEmail("student@example.com");
		student.setPassword("secret");
		student.setFirstName("Jane");
		student.setLastName("Doe");
		student.setStudentNo("22000001");
		student.setDepartment("Computer Engineering");
		student.setYearOfEnrollment(2023);

		Academic_Semester semester = new Academic_Semester();
		semester.setSemesterId(3L);

		Internship_Application application = new Internship_Application();
		application.setApplicationId(11L);
		application.setStudent(student);
		application.setAcademicSemester(semester);
		application.setCompanyName("Example Company");
		application.setCompanyTaxId("1234567890");
		application.setSupervisorEmail("mentor@example.com");
		application.setStartDate(LocalDate.of(2026, 7, 1));
		application.setEndDate(LocalDate.of(2026, 8, 1));
		application.setStatus("APPROVED");
		return application;
	}
}
