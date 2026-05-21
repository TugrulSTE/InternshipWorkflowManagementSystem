package com.internship.management.internshipmanagementbackend.service;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.internship.management.internshipmanagementbackend.dto.SupervisorDocumentDraftRequest;
import com.internship.management.internshipmanagementbackend.dto.SupervisorDocumentDraftResponse;
import com.internship.management.internshipmanagementbackend.model.Company_Evaluation;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.CompanyEvaluationRepository;

@Service
public class SupervisorDocumentService {

	private static final String DRAFT_STATUS = "DRAFT";
	private static final String COMPLETED_STATUS = "COMPLETED";
	private static final String NOT_STARTED_STATUS = "NOT_STARTED";

	private final CompanyEvaluationRepository companyEvaluationRepository;
	private final SupervisorTokenService supervisorTokenService;

	public SupervisorDocumentService(
		CompanyEvaluationRepository companyEvaluationRepository,
		SupervisorTokenService supervisorTokenService
	) {
		this.companyEvaluationRepository = companyEvaluationRepository;
		this.supervisorTokenService = supervisorTokenService;
	}

	@Transactional(readOnly = true)
	public SupervisorDocumentDraftResponse getDraft(String supervisorAccessToken) {
		Internship_Application application = supervisorTokenService.findVerifiedAccess(supervisorAccessToken);
		return companyEvaluationRepository.findByApplicationApplicationId(application.getApplicationId())
			.map(this::toResponse)
			.orElseGet(() -> emptyResponse(application));
	}

	@Transactional
	public SupervisorDocumentDraftResponse saveDraft(SupervisorDocumentDraftRequest request) {
		return saveDocument(request, DRAFT_STATUS);
	}

	@Transactional
	public SupervisorDocumentDraftResponse completeDocument(SupervisorDocumentDraftRequest request) {
		return saveDocument(request, COMPLETED_STATUS);
	}

	private SupervisorDocumentDraftResponse saveDocument(SupervisorDocumentDraftRequest request, String documentStatus) {
		if (request == null) {
			throw new IllegalArgumentException("document draft request is required.");
		}
		validateDraft(request);

		Internship_Application application = supervisorTokenService.findVerifiedAccess(request.supervisor_access_token());
		Company_Evaluation evaluation = companyEvaluationRepository
			.findByApplicationApplicationId(application.getApplicationId())
			.orElseGet(Company_Evaluation::new);

		evaluation.setApplication(application);
		evaluation.setEngineerName(clean(request.engineer_name()));
		evaluation.setEngineerProfession(clean(request.engineer_profession()));
		evaluation.setEngineerDepartment(clean(request.engineer_department()));
		evaluation.setSupervisorDepartment(clean(request.supervisor_department()));
		evaluation.setGrade(request.grade());
		evaluation.setAbsentDays(request.absent_days());
		evaluation.setCompanyComment(clean(request.company_comment()));
		evaluation.setDocumentStatus(documentStatus);
		evaluation.setDraftSavedAt(Instant.now());

		Company_Evaluation savedEvaluation = companyEvaluationRepository.save(evaluation);
		application.setCompanyEvaluation(savedEvaluation);
		return toResponse(savedEvaluation);
	}

	private void validateDraft(SupervisorDocumentDraftRequest request) {
		requireText(request.engineer_name(), "engineer_name is required.");
		requireText(request.engineer_profession(), "engineer_profession is required.");
		requireText(request.engineer_department(), "engineer_department is required.");
		requireText(request.supervisor_department(), "supervisor_department is required.");
		if (request.grade() == null) {
			throw new IllegalArgumentException("grade is required.");
		}
		if (request.grade() < 0 || request.grade() > 100) {
			throw new IllegalArgumentException("grade must be between 0 and 100.");
		}
		if (request.absent_days() == null) {
			throw new IllegalArgumentException("absent_days is required.");
		}
		if (request.absent_days() < 0) {
			throw new IllegalArgumentException("absent_days must be zero or greater.");
		}
	}

	private void requireText(String value, String message) {
		if (!StringUtils.hasText(value)) {
			throw new IllegalArgumentException(message);
		}
	}

	private String clean(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}

	private SupervisorDocumentDraftResponse emptyResponse(Internship_Application application) {
		Student student = application.getStudent();
		return new SupervisorDocumentDraftResponse(
			application.getApplicationId(),
			student.getFirstName() + " " + student.getLastName(),
			student.getStudentNo(),
			student.getDepartment(),
			application.getCompanyName(),
			application.getSupervisorEmail(),
			null,
			null,
			null,
			null,
			null,
			null,
			null,
			NOT_STARTED_STATUS,
			null
		);
	}

	private SupervisorDocumentDraftResponse toResponse(Company_Evaluation evaluation) {
		Internship_Application application = evaluation.getApplication();
		Student student = application.getStudent();
		return new SupervisorDocumentDraftResponse(
			application.getApplicationId(),
			student.getFirstName() + " " + student.getLastName(),
			student.getStudentNo(),
			student.getDepartment(),
			application.getCompanyName(),
			application.getSupervisorEmail(),
			evaluation.getEngineerName(),
			evaluation.getEngineerProfession(),
			evaluation.getEngineerDepartment(),
			evaluation.getSupervisorDepartment(),
			evaluation.getGrade(),
			evaluation.getAbsentDays(),
			evaluation.getCompanyComment(),
			evaluation.getDocumentStatus(),
			evaluation.getDraftSavedAt()
		);
	}
}
