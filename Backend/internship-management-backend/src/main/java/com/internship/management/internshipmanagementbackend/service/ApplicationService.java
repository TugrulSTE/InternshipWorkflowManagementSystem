package com.internship.management.internshipmanagementbackend.service;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.internship.management.internshipmanagementbackend.dto.ApplicationDetailResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationMutationResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationPdfResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationRequest;
import com.internship.management.internshipmanagementbackend.dto.ApplicationSummaryResponse;
import com.internship.management.internshipmanagementbackend.model.Academic_Semester;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.AcademicSemesterRepository;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.repository.StudentRepository;

@Service
public class ApplicationService {

    private final InternshipApplicationRepository applicationRepository;
    private final StudentRepository studentRepository;
    private final AcademicSemesterRepository academicSemesterRepository;

    public ApplicationService(
        InternshipApplicationRepository applicationRepository,
        StudentRepository studentRepository,
        AcademicSemesterRepository academicSemesterRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.studentRepository = studentRepository;
        this.academicSemesterRepository = academicSemesterRepository;
    }

    @Transactional
    public ApplicationMutationResponse createApplication(ApplicationRequest request) {
        validateRequest(request, true);

        Student student = findStudent(request.getUser_id());
        Academic_Semester semester = findSemester(request.getSemester_id());

        Internship_Application application = new Internship_Application();
        applyRequest(application, request, student, semester, true);

        Internship_Application savedApplication = applicationRepository.save(application);
        return new ApplicationMutationResponse(
            savedApplication.getApplicationId(),
            savedApplication.getStatus(),
            "Application created successfully."
        );
    }

    @Transactional
    public ApplicationMutationResponse updateApplication(Long applicationId, ApplicationRequest request) {
        validateRequest(request, false);

        Internship_Application application = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new NoSuchElementException("Application not found."));

        Student student = findStudent(request.getUser_id());
        Academic_Semester semester = findSemester(request.getSemester_id());

        applyRequest(application, request, student, semester, false);

        Internship_Application savedApplication = applicationRepository.save(application);
        return new ApplicationMutationResponse(
            savedApplication.getApplicationId(),
            savedApplication.getStatus(),
            "Application updated successfully."
        );
    }

    @Transactional(readOnly = true)
    public List<ApplicationSummaryResponse> listApplications(Long userId) {
        return listApplications(userId, null);
    }

    @Transactional(readOnly = true)
    public List<ApplicationSummaryResponse> listApplications(Long userId, Long semesterId) {
        if (semesterId != null && userId == null) {
            return applicationRepository.findByAcademicSemester_SemesterIdOrderByApplicationIdDesc(semesterId).stream()
                .map(this::toSummaryResponse)
                .toList();
        }

        if (semesterId == null && userId != null) {
            return applicationRepository.findByStudent_UserIdOrderByApplicationIdDesc(userId).stream()
                .map(this::toSummaryResponse)
                .toList();
        }

        if (semesterId == null) {
            throw new IllegalArgumentException("Either user_id or semester_id is required.");
        }

        throw new IllegalArgumentException("Send either user_id or semester_id, not both.");
    }

    @Transactional(readOnly = true)
    public ApplicationDetailResponse getApplication(Long applicationId) {
        Internship_Application application = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new NoSuchElementException("Application not found."));

        return toDetailResponse(application);
    }

    @Transactional(readOnly = true)
    public ApplicationPdfResponse getApplicationPdf(Long applicationId) {
        Internship_Application application = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new NoSuchElementException("Application not found."));

        if (application.getReportPdf() == null || application.getReportPdf().length == 0) {
            throw new NoSuchElementException("Application PDF not found.");
        }

        return new ApplicationPdfResponse(
            application.getReportPdf(),
            application.getReportPdfFileName(),
            normalizeContentType(application.getReportPdfContentType())
        );
    }

    private void applyRequest(
        Internship_Application application,
        ApplicationRequest request,
        Student student,
        Academic_Semester semester,
        boolean requirePdf
    ) {
        application.setStudent(student);
        application.setAcademicSemester(semester);
        application.setCompanyName(normalizeRequiredText("company_name", request.getCompany_name()));
        application.setCompanyTaxId(normalizeRequiredText("company_tax_id", request.getCompany_tax_id()));
        application.setSupervisorEmail(normalizeRequiredText("supervisor_email", request.getSupervisor_email()));
        application.setStartDate(requireDate("start_date", request.getStart_date()));
        application.setEndDate(requireDate("end_date", request.getEnd_date()));

        if (application.getEndDate().isBefore(application.getStartDate())) {
            throw new IllegalArgumentException("end_date cannot be before start_date.");
        }

        // Set attendance percentage
        if (request.getAttendance_percentage() != null) {
            application.setAttendancePercentage(request.getAttendance_percentage());
        } else {
            application.setAttendancePercentage(100.0); // Default value
        }

        MultipartFile reportPdf = request.getReport_pdf();
        if (hasPdf(reportPdf)) {
            applyPdf(application, reportPdf);
        } else if (requirePdf) {
            throw new IllegalArgumentException("report_pdf is required.");
        }
    }

    private void applyPdf(Internship_Application application, MultipartFile reportPdf) {
        validatePdf(reportPdf);

        try {
            application.setReportPdf(reportPdf.getBytes());
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read the uploaded PDF.", exception);
        }

        application.setReportPdfFileName(StringUtils.getFilename(reportPdf.getOriginalFilename()));
        application.setReportPdfContentType(normalizeContentType(reportPdf.getContentType()));
    }

    private void validateRequest(ApplicationRequest request, boolean requirePdf) {
        if (request.getUser_id() == null) {
            throw new IllegalArgumentException("user_id is required.");
        }
        if (request.getSemester_id() == null) {
            throw new IllegalArgumentException("semester_id is required.");
        }
        normalizeRequiredText("company_name", request.getCompany_name());
        normalizeRequiredText("company_tax_id", request.getCompany_tax_id());
        normalizeRequiredText("supervisor_email", request.getSupervisor_email());
        requireDate("start_date", request.getStart_date());
        requireDate("end_date", request.getEnd_date());

        if (requirePdf && !hasPdf(request.getReport_pdf())) {
            throw new IllegalArgumentException("report_pdf is required.");
        }
        if (!requirePdf && hasPdf(request.getReport_pdf())) {
            validatePdf(request.getReport_pdf());
        }
    }

    private Student findStudent(Long userId) {
        Student student = studentRepository.findById(userId)
          .orElseThrow(() -> new IllegalArgumentException("Student is not in the imported Excel list."));

        String studentNo = student.getStudentNo();
        if (!StringUtils.hasText(studentNo)) {
          throw new IllegalArgumentException("Student is not in the imported Excel list.");
        }

        if (!studentRepository.existsByStudentNo(studentNo.trim())) {
          throw new IllegalArgumentException("Student is not in the imported Excel list.");
        }

        if (!student.isEligibleForInternship()) {
          throw new IllegalArgumentException("Student is not eligible for internship.");
        }

        return student;
    }

    private Academic_Semester findSemester(Long semesterId) {
        return academicSemesterRepository.findById(semesterId)
            .orElseThrow(() -> new IllegalArgumentException("Invalid semester_id."));
    }

    private boolean hasPdf(MultipartFile reportPdf) {
        return reportPdf != null && !reportPdf.isEmpty();
    }

    private void validatePdf(MultipartFile reportPdf) {
        String fileName = reportPdf.getOriginalFilename();
        if (!StringUtils.hasText(fileName) || !fileName.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF files are allowed.");
        }

        String contentType = reportPdf.getContentType();
        if (StringUtils.hasText(contentType) && !"application/pdf".equalsIgnoreCase(contentType)) {
            throw new IllegalArgumentException("Only PDF files are allowed.");
        }
    }

    private String normalizeRequiredText(String fieldName, String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }

    private LocalDate requireDate(String fieldName, LocalDate value) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value;
    }

    private String normalizeContentType(String contentType) {
        if (!StringUtils.hasText(contentType)) {
            return "application/pdf";
        }
        return contentType;
    }

    private ApplicationSummaryResponse toSummaryResponse(Internship_Application application) {
        return new ApplicationSummaryResponse(
            application.getApplicationId(),
            application.getCompanyName(),
            application.getStartDate(),
            application.getEndDate(),
            application.getStatus()
        );
    }

    private ApplicationDetailResponse toDetailResponse(Internship_Application application) {
        return new ApplicationDetailResponse(
            application.getApplicationId(),
            application.getStudent().getUserId(),
            application.getAcademicSemester().getSemesterId(),
            application.getCompanyName(),
            application.getCompanyTaxId(),
            application.getSupervisorEmail(),
            application.getStartDate(),
            application.getEndDate(),
            application.getStatus()
        );
    }
}
