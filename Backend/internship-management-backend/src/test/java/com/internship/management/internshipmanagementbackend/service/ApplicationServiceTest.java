package com.internship.management.internshipmanagementbackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.internship.management.internshipmanagementbackend.dto.ApplicationDetailResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationMutationResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationRequest;
import com.internship.management.internshipmanagementbackend.dto.ApplicationSummaryResponse;
import com.internship.management.internshipmanagementbackend.model.Academic_Semester;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.AcademicSemesterRepository;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.repository.StudentRepository;

@ExtendWith(MockitoExtension.class)
public class ApplicationServiceTest {

    @Mock
    private InternshipApplicationRepository applicationRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private AcademicSemesterRepository academicSemesterRepository;

    private ApplicationService applicationService;

    private Student testStudent;
    private Academic_Semester testSemester;
    private ApplicationRequest validRequest;

    @BeforeEach
    void setUp() {
        applicationService = new ApplicationService(
            applicationRepository,
            studentRepository,
            academicSemesterRepository
        );

        // Setup test data
        testStudent = new Student();
        testStudent.setUserId(1L);
        testStudent.setEmail("student@example.com");
        testStudent.setFirstName("John");
        testStudent.setLastName("Doe");
        testStudent.setStudentNo("2200000112");
        testStudent.setDepartment("CS");
        lenient().when(studentRepository.existsByStudentNo("2200000112")).thenReturn(true);

        testSemester = new Academic_Semester();
        testSemester.setSemesterId(1L);
        testSemester.setTermName("2025-2026 Spring");
        testSemester.setStartDate(LocalDate.of(2025, 9, 1));
        testSemester.setEndDate(LocalDate.of(2026, 6, 30));
        testSemester.setDeadline(LocalDate.of(2026, 5, 1));

        // Setup valid request
        validRequest = new ApplicationRequest();
        validRequest.setUser_id(1L);
        validRequest.setSemester_id(1L);
        validRequest.setCompany_name("Acme Corp");
        validRequest.setCompany_tax_id("1234567890");
        validRequest.setSupervisor_email("supervisor@acme.com");
        validRequest.setStart_date(LocalDate.of(2026, 6, 1));
        validRequest.setEnd_date(LocalDate.of(2026, 8, 31));
            validRequest.setReport_pdf(createMockPdf());
    }

    // ==================== CREATE APPLICATION TESTS ====================

    @Test
    void createApplicationSuccessfullyWithValidRequest() {
        // Arrange
        when(studentRepository.findById(1L)).thenReturn(Optional.of(testStudent));
        when(academicSemesterRepository.findById(1L)).thenReturn(Optional.of(testSemester));

        Internship_Application expectedApp = new Internship_Application();
        expectedApp.setApplicationId(1L);
        expectedApp.setStudent(testStudent);
        expectedApp.setAcademicSemester(testSemester);
        expectedApp.setCompanyName("Acme Corp");
        expectedApp.setStatus("Pending Review");

        when(applicationRepository.save(any(Internship_Application.class))).thenReturn(expectedApp);

        // Act
        ApplicationMutationResponse response = applicationService.createApplication(validRequest);

        // Assert
        assertThat(response.application_id()).isEqualTo(1L);
        assertThat(response.status()).isEqualTo("Pending Review");
        assertThat(response.message()).isEqualTo("Application created successfully.");

        verify(applicationRepository, times(1)).save(any(Internship_Application.class));
    }

    @Test
    void createApplicationWithoutPdfThrowsException() {
        // Arrange
        validRequest.setReport_pdf(null);

        // Act & Assert
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("report_pdf is required.");

        verify(applicationRepository, never()).save(any());
    }

    @Test
    void createApplicationWithMissingCompanyNameThrowsException() {
        // Arrange
        validRequest.setCompany_name(null);

        // Act & Assert - Fails before reaching repo calls
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("company_name is required.");
    }

    @Test
    void createApplicationWithWhitespaceCompanyNameThrowsException() {
        // Arrange
        validRequest.setCompany_name("   ");

        // Act & Assert - Fails before reaching repo calls
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("company_name is required.");
    }

    @Test
    void createApplicationWithMissingCompanyTaxIdThrowsException() {
        // Arrange
        validRequest.setCompany_tax_id(null);

        // Act & Assert - Fails before reaching repo calls
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("company_tax_id is required.");
    }

    @Test
    void createApplicationWithMissingSupervisorEmailThrowsException() {
        // Arrange
        validRequest.setSupervisor_email(null);

        // Act & Assert - Fails before reaching repo calls
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("supervisor_email is required.");
    }

    @Test
    void createApplicationWithMissingStartDateThrowsException() {
        // Arrange
        validRequest.setStart_date(null);

        // Act & Assert - Fails before reaching repo calls
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("start_date is required.");
    }

    @Test
    void createApplicationWithMissingEndDateThrowsException() {
        // Arrange
        validRequest.setEnd_date(null);

        // Act & Assert - Fails before reaching repo calls
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("end_date is required.");
    }

    @Test
    void createApplicationEndDateBeforeStartDateThrowsException() {
        // Arrange
        validRequest.setStart_date(LocalDate.of(2026, 8, 31));
        validRequest.setEnd_date(LocalDate.of(2026, 6, 1));
        when(studentRepository.findById(1L)).thenReturn(Optional.of(testStudent));
        when(academicSemesterRepository.findById(1L)).thenReturn(Optional.of(testSemester));

        // Act & Assert
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("end_date cannot be before start_date.");
    }

    @Test
    void createApplicationWithInvalidUserIdThrowsException() {
        // Arrange
        validRequest.setUser_id(999L);
        when(studentRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
            .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("Student is not in the imported Excel list.");
    }

      @Test
      void createApplicationWithMissingStudentNoThrowsException() {
        // Arrange
        testStudent.setStudentNo("   ");
        when(studentRepository.findById(1L)).thenReturn(Optional.of(testStudent));

        // Act & Assert
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("Student is not in the imported Excel list.");
      }

    @Test
    void createApplicationWithInvalidSemesterIdThrowsException() {
        // Arrange
        validRequest.setSemester_id(999L);
        when(studentRepository.findById(1L)).thenReturn(Optional.of(testStudent));
        when(academicSemesterRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> applicationService.createApplication(validRequest))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Invalid semester_id.");
    }

    @Test
    void createApplicationTrimsWhitespaceFromFields() {
        // Arrange
        validRequest.setCompany_name("  Acme Corp  ");
        validRequest.setCompany_tax_id("  1234567890  ");
        validRequest.setSupervisor_email("  supervisor@acme.com  ");

        when(studentRepository.findById(1L)).thenReturn(Optional.of(testStudent));
        when(academicSemesterRepository.findById(1L)).thenReturn(Optional.of(testSemester));

        ArgumentCaptor<Internship_Application> captor = ArgumentCaptor.forClass(Internship_Application.class);

        Internship_Application saved = new Internship_Application();
        saved.setApplicationId(1L);
        when(applicationRepository.save(any())).thenReturn(saved);

        // Act
        applicationService.createApplication(validRequest);

        // Assert
        verify(applicationRepository).save(captor.capture());
        Internship_Application captured = captor.getValue();
        assertThat(captured.getCompanyName()).isEqualTo("Acme Corp");
        assertThat(captured.getCompanyTaxId()).isEqualTo("1234567890");
        assertThat(captured.getSupervisorEmail()).isEqualTo("supervisor@acme.com");
    }

    @Test
      void createApplicationSetsPdfCorrectly() {
        // Arrange
        when(studentRepository.findById(1L)).thenReturn(Optional.of(testStudent));
        when(academicSemesterRepository.findById(1L)).thenReturn(Optional.of(testSemester));

        ArgumentCaptor<Internship_Application> captor = ArgumentCaptor.forClass(Internship_Application.class);

        Internship_Application saved = new Internship_Application();
        saved.setApplicationId(1L);
        when(applicationRepository.save(any())).thenReturn(saved);

        // Act
        applicationService.createApplication(validRequest);

        // Assert
        verify(applicationRepository).save(captor.capture());
        Internship_Application captured = captor.getValue();
        assertThat(captured.getReportPdf()).isNotNull();
        assertThat(captured.getReportPdfFileName()).isEqualTo("report.pdf");
        assertThat(captured.getReportPdfContentType()).isEqualTo("application/pdf");
    }

    @Test
    void createApplicationSetsAttendancePercentageToDefault() {
        // Arrange
        validRequest.setAttendance_percentage(null);
        when(studentRepository.findById(1L)).thenReturn(Optional.of(testStudent));
        when(academicSemesterRepository.findById(1L)).thenReturn(Optional.of(testSemester));

        ArgumentCaptor<Internship_Application> captor = ArgumentCaptor.forClass(Internship_Application.class);

        Internship_Application saved = new Internship_Application();
        saved.setApplicationId(1L);
        when(applicationRepository.save(any())).thenReturn(saved);

        // Act
        applicationService.createApplication(validRequest);

        // Assert
        verify(applicationRepository).save(captor.capture());
        Internship_Application captured = captor.getValue();
        assertThat(captured.getAttendancePercentage()).isEqualTo(100.0);
    }

    @Test
    void createApplicationSetsCustomAttendancePercentage() {
        // Arrange
        validRequest.setAttendance_percentage(95.5);
        when(studentRepository.findById(1L)).thenReturn(Optional.of(testStudent));
        when(academicSemesterRepository.findById(1L)).thenReturn(Optional.of(testSemester));

        ArgumentCaptor<Internship_Application> captor = ArgumentCaptor.forClass(Internship_Application.class);

        Internship_Application saved = new Internship_Application();
        saved.setApplicationId(1L);
        when(applicationRepository.save(any())).thenReturn(saved);

        // Act
        applicationService.createApplication(validRequest);

        // Assert
        verify(applicationRepository).save(captor.capture());
        Internship_Application captured = captor.getValue();
        assertThat(captured.getAttendancePercentage()).isEqualTo(95.5);
    }

    // ==================== UPDATE APPLICATION TESTS ====================

    @Test
    void updateApplicationSuccessfullyWithValidRequest() {
        // Arrange
        Internship_Application existing = new Internship_Application();
        existing.setApplicationId(1L);
        existing.setStudent(testStudent);
        existing.setAcademicSemester(testSemester);
        existing.setCompanyName("Old Company");
        existing.setStatus("Pending Review");

        when(applicationRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(studentRepository.findById(1L)).thenReturn(Optional.of(testStudent));
        when(academicSemesterRepository.findById(1L)).thenReturn(Optional.of(testSemester));

        when(applicationRepository.save(any())).thenReturn(existing);

        // Act
        ApplicationMutationResponse response = applicationService.updateApplication(1L, validRequest);

        // Assert
        assertThat(response.application_id()).isEqualTo(1L);
        assertThat(response.message()).isEqualTo("Application updated successfully.");
    }

    @Test
    void updateApplicationWithoutPdfKeepsExisting() {
        // Arrange
        byte[] existingPdf = "old-pdf-content".getBytes();

        Internship_Application existing = new Internship_Application();
        existing.setApplicationId(1L);
        existing.setStudent(testStudent);
        existing.setAcademicSemester(testSemester);
        existing.setCompanyName("Old Company");
        existing.setReportPdf(existingPdf);
        existing.setReportPdfFileName("old_report.pdf");
        existing.setStatus("Pending Review");

        validRequest.setReport_pdf(null);

        when(applicationRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(studentRepository.findById(1L)).thenReturn(Optional.of(testStudent));
        when(academicSemesterRepository.findById(1L)).thenReturn(Optional.of(testSemester));

        ArgumentCaptor<Internship_Application> captor = ArgumentCaptor.forClass(Internship_Application.class);
        when(applicationRepository.save(any())).thenReturn(existing);

        // Act
        applicationService.updateApplication(1L, validRequest);

        // Assert
        verify(applicationRepository).save(captor.capture());
        Internship_Application captured = captor.getValue();
        assertThat(captured.getReportPdf()).isEqualTo(existingPdf);
    }

    @Test
    void updateNonExistentApplicationThrowsException() {
        // Arrange
        when(applicationRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> applicationService.updateApplication(999L, validRequest))
            .isInstanceOf(NoSuchElementException.class)
            .hasMessage("Application not found.");
    }

    // ==================== LIST APPLICATIONS TESTS ====================

    @Test
    void listApplicationsByUserIdReturnsCorrectApplications() {
        // Arrange
        Internship_Application app1 = createTestApplication(1L, "Company A", testStudent, testSemester);
        Internship_Application app2 = createTestApplication(2L, "Company B", testStudent, testSemester);

        when(applicationRepository.findByStudent_UserIdOrderByApplicationIdDesc(1L))
            .thenReturn(Arrays.asList(app2, app1)); // Reverse order

        // Act
        List<ApplicationSummaryResponse> result = applicationService.listApplications(1L);

        // Assert
        assertThat(result).hasSize(2);
        assertThat(result.get(0).application_id()).isEqualTo(2L);
        assertThat(result.get(0).company_name()).isEqualTo("Company B");
        assertThat(result.get(1).application_id()).isEqualTo(1L);
        assertThat(result.get(1).company_name()).isEqualTo("Company A");
    }

    @Test
    void listApplicationsBySemesterIdReturnsCorrectApplications() {
        // Arrange
        Student student2 = new Student();
        student2.setUserId(2L);

        Internship_Application app1 = createTestApplication(1L, "Company A", testStudent, testSemester);
        Internship_Application app2 = createTestApplication(2L, "Company B", student2, testSemester);

        when(applicationRepository.findByAcademicSemester_SemesterIdOrderByApplicationIdDesc(1L))
            .thenReturn(Arrays.asList(app2, app1));

        // Act
        List<ApplicationSummaryResponse> result = applicationService.listApplications(null, 1L);

        // Assert
        assertThat(result).hasSize(2);
    }

    @Test
    void listApplicationsWithBothUserAndSemesterIdThrowsException() {
        // Act & Assert
        assertThatThrownBy(() -> applicationService.listApplications(1L, 1L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Send either user_id or semester_id, not both.");
    }

    @Test
    void listApplicationsWithNeitherUserNorSemesterIdThrowsException() {
        // Act & Assert
        assertThatThrownBy(() -> applicationService.listApplications(null, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Either user_id or semester_id is required.");
    }

    // ==================== GET APPLICATION TESTS ====================

    @Test
    void getApplicationReturnsCorrectDetails() {
        // Arrange
        Internship_Application app = createTestApplication(1L, "Test Company", testStudent, testSemester);
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(app));

        // Act
        ApplicationDetailResponse response = applicationService.getApplication(1L);

        // Assert
        assertThat(response.application_id()).isEqualTo(1L);
        assertThat(response.user_id()).isEqualTo(1L);
        assertThat(response.semester_id()).isEqualTo(1L);
        assertThat(response.company_name()).isEqualTo("Test Company");
    }

    @Test
    void getNonExistentApplicationThrowsException() {
        // Arrange
        when(applicationRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> applicationService.getApplication(999L))
            .isInstanceOf(NoSuchElementException.class)
            .hasMessage("Application not found.");
    }

    // ==================== HELPER METHODS ====================

      private MockMultipartFile createMockPdf() {
        return new MockMultipartFile(
            "report_pdf",
          "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );
    }

    private Internship_Application createTestApplication(
        Long id,
        String companyName,
        Student student,
        Academic_Semester semester
    ) {
        Internship_Application app = new Internship_Application();
        app.setApplicationId(id);
        app.setStudent(student);
        app.setAcademicSemester(semester);
        app.setCompanyName(companyName);
        app.setCompanyTaxId("1234567890");
        app.setSupervisorEmail("supervisor@company.com");
        app.setStartDate(LocalDate.of(2026, 6, 1));
        app.setEndDate(LocalDate.of(2026, 8, 31));
        app.setReportPdf("pdf".getBytes());
        app.setReportPdfFileName("report.pdf");
        app.setReportPdfContentType("application/pdf");
        app.setStatus("Pending Review");
        return app;
    }
}

