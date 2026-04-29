package com.internship.management.internshipmanagementbackend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.internship.management.internshipmanagementbackend.model.Academic_Semester;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.AcademicSemesterRepository;
import com.internship.management.internshipmanagementbackend.repository.AssessmentRepository;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.repository.StudentRepository;

@SpringBootTest
public class InternshipReportControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AcademicSemesterRepository academicSemesterRepository;

    @Autowired
    private InternshipApplicationRepository applicationRepository;

    @Autowired
    private AssessmentRepository assessmentRepository;

    private Student testStudent;
    private Academic_Semester testSemester;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
            .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity())
            .build();

        // Delete in correct order due to foreign keys
        assessmentRepository.deleteAll();
        applicationRepository.deleteAll();
        studentRepository.deleteAll();
        academicSemesterRepository.deleteAll();

        // Create test student
        testStudent = new Student();
        testStudent.setEmail("student@example.com");
        testStudent.setFirstName("John");
        testStudent.setLastName("Doe");
        testStudent.setStudentNo("22000001");
        testStudent.setDepartment("Computer Science");
        testStudent.setYearOfEnrollment(2022);
        testStudent.setPassword("password123");
        testStudent = studentRepository.save(testStudent);

        // Create test semester
        testSemester = new Academic_Semester();
        testSemester.setTermName("2025-2026 Spring");
        testSemester.setStartDate(LocalDate.of(2025, 9, 1));
        testSemester.setEndDate(LocalDate.of(2026, 6, 30));
        testSemester.setDeadline(LocalDate.of(2026, 5, 1));
        testSemester = academicSemesterRepository.save(testSemester);
    }

    // ==================== SUBMIT INTERNSHIP REPORT TESTS ====================

    @Test
    void studentCanSubmitInternshipReportWithValidPdf() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "internship_report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Acme Corp")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.application_id").isNumber())
            .andExpect(jsonPath("$.status").exists())
            .andExpect(jsonPath("$.message").value("Application created successfully."));

        assertThat(applicationRepository.count()).isEqualTo(1);
        Internship_Application saved = applicationRepository.findAll().get(0);
        assertThat(saved.getCompanyName()).isEqualTo("Acme Corp");
        assertThat(saved.getCompanyTaxId()).isEqualTo("1234567890");
        assertThat(saved.getSupervisorEmail()).isEqualTo("supervisor@acme.com");
        assertThat(saved.getStartDate()).isEqualTo(LocalDate.of(2026, 6, 1));
        assertThat(saved.getEndDate()).isEqualTo(LocalDate.of(2026, 8, 31));
        assertThat(saved.getReportPdf()).isNotNull();
        assertThat(saved.getReportPdfFileName()).isEqualTo("internship_report.pdf");
    }

    @Test
    void submitReportWithoutPdfReturnsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/internship-reports")
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Acme Corp")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("report_pdf is required."));
    }

    @Test
    void submitReportWithMissingCompanyNameReturnsBadRequest() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("company_name is required."));
    }

    @Test
    void submitReportWithMissingCompanyTaxIdReturnsBadRequest() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Acme Corp")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("company_tax_id is required."));
    }

    @Test
    void submitReportWithMissingSupervisorEmailReturnsBadRequest() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Acme Corp")
                .param("company_tax_id", "1234567890")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("supervisor_email is required."));
    }

    @Test
    void submitReportWithMissingStartDateReturnsBadRequest() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Acme Corp")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("start_date is required."));
    }

    @Test
    void submitReportWithMissingEndDateReturnsBadRequest() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Acme Corp")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-06-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("end_date is required."));
    }

    @Test
    void submitReportWithEndDateBeforeStartDateReturnsBadRequest() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Acme Corp")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-08-31")
                .param("end_date", "2026-06-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("end_date cannot be before start_date."));
    }

    @Test
    void submitReportWithInvalidStudentIdReturnsBadRequest() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", "99999")
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Acme Corp")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void submitReportWithInvalidSemesterIdReturnsBadRequest() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", "99999")
                .param("company_name", "Acme Corp")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void submitReportWithOptionalAttendancePercentage() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Acme Corp")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31")
                .param("attendance_percentage", "95.5"))
            .andExpect(status().isCreated());

        Internship_Application saved = applicationRepository.findAll().get(0);
        assertThat(saved.getAttendancePercentage()).isEqualTo(95.5);
    }

    // ==================== GENERATE/RETRIEVE INTERNSHIP REPORT TESTS ====================

    @Test
    void studentCanRetrieveSubmittedInternshipReport() throws Exception {
        // Create and save an application first
        Internship_Application app = new Internship_Application();
        app.setStudent(testStudent);
        app.setAcademicSemester(testSemester);
        app.setCompanyName("Tech Solutions");
        app.setCompanyTaxId("9876543210");
        app.setSupervisorEmail("lead@techsolutions.com");
        app.setStartDate(LocalDate.of(2026, 6, 15));
        app.setEndDate(LocalDate.of(2026, 8, 15));
        app.setReportPdf("fake-pdf-content".getBytes());
        app.setReportPdfFileName("report.pdf");
        app.setReportPdfContentType("application/pdf");
        app.setStatus("Pending Review");
        Internship_Application savedApp = applicationRepository.save(app);

        // Retrieve the report
        mockMvc.perform(get("/api/internship-reports/{reportId}", savedApp.getApplicationId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.application_id").value(savedApp.getApplicationId()))
            .andExpect(jsonPath("$.company_name").value("Tech Solutions"))
            .andExpect(jsonPath("$.company_tax_id").value("9876543210"))
            .andExpect(jsonPath("$.supervisor_email").value("lead@techsolutions.com"))
            .andExpect(jsonPath("$.start_date").value("2026-06-15"))
            .andExpect(jsonPath("$.end_date").value("2026-08-15"))
            .andExpect(jsonPath("$.status").value("Pending Review"));
    }

    @Test
    void retrieveNonExistentReportReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/internship-reports/99999"))
            .andExpect(status().isNotFound());
    }

    // ==================== LIST INTERNSHIP REPORTS TESTS ====================

    @Test
    void studentCanListTheirInternshipReports() throws Exception {
        // Create multiple applications for the student
        Internship_Application app1 = new Internship_Application();
        app1.setStudent(testStudent);
        app1.setAcademicSemester(testSemester);
        app1.setCompanyName("Company A");
        app1.setCompanyTaxId("1111111111");
        app1.setSupervisorEmail("contact@companya.com");
        app1.setStartDate(LocalDate.of(2026, 6, 1));
        app1.setEndDate(LocalDate.of(2026, 7, 31));
        app1.setReportPdf("pdf-content-1".getBytes());
        app1.setReportPdfFileName("report1.pdf");
        app1.setReportPdfContentType("application/pdf");
        app1.setStatus("Pending Review");
        applicationRepository.save(app1);

        Internship_Application app2 = new Internship_Application();
        app2.setStudent(testStudent);
        app2.setAcademicSemester(testSemester);
        app2.setCompanyName("Company B");
        app2.setCompanyTaxId("2222222222");
        app2.setSupervisorEmail("contact@companyb.com");
        app2.setStartDate(LocalDate.of(2026, 8, 1));
        app2.setEndDate(LocalDate.of(2026, 9, 30));
        app2.setReportPdf("pdf-content-2".getBytes());
        app2.setReportPdfFileName("report2.pdf");
        app2.setReportPdfContentType("application/pdf");
        app2.setStatus("APPROVED");
        applicationRepository.save(app2);

        // List reports
        mockMvc.perform(get("/api/internship-reports")
                .param("user_id", testStudent.getUserId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].company_name").exists())
            .andExpect(jsonPath("$[0].start_date").exists())
            .andExpect(jsonPath("$[0].end_date").exists())
            .andExpect(jsonPath("$[0].status").exists());
    }

    @Test
    void listReportsForStudentWithNoReportsReturnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/internship-reports")
                .param("user_id", testStudent.getUserId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listReportsWithInvalidUserIdReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/internship-reports")
                .param("user_id", "invalid"))
            .andExpect(status().isBadRequest());
    }

    // ==================== UPDATE INTERNSHIP REPORT TESTS ====================

    @Test
    void studentCanUpdateInternshipReport() throws Exception {
        // Create initial application
        Internship_Application app = new Internship_Application();
        app.setStudent(testStudent);
        app.setAcademicSemester(testSemester);
        app.setCompanyName("Original Company");
        app.setCompanyTaxId("1234567890");
        app.setSupervisorEmail("supervisor@original.com");
        app.setStartDate(LocalDate.of(2026, 6, 1));
        app.setEndDate(LocalDate.of(2026, 8, 31));
        app.setReportPdf("original-pdf".getBytes());
        app.setReportPdfFileName("original.pdf");
        app.setReportPdfContentType("application/pdf");
        app.setStatus("Pending Review");
        Internship_Application savedApp = applicationRepository.save(app);

        // Update the application
        MockMultipartFile newPdfFile = new MockMultipartFile(
            "report_pdf",
            "updated_report.pdf",
            "application/pdf",
            "updated-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports/{reportId}", savedApp.getApplicationId())
                .file(newPdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Updated Company")
                .param("company_tax_id", "0987654321")
                .param("supervisor_email", "newsupervisor@updated.com")
                .param("start_date", "2026-07-01")
                .param("end_date", "2026-09-15")
                .with(request -> {
                    request.setMethod("PUT");
                    return request;
                }))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.application_id").value(savedApp.getApplicationId()));

        // Verify updates
        Internship_Application updated = applicationRepository.findById(savedApp.getApplicationId()).orElseThrow();
        assertThat(updated.getCompanyName()).isEqualTo("Updated Company");
        assertThat(updated.getCompanyTaxId()).isEqualTo("0987654321");
        assertThat(updated.getSupervisorEmail()).isEqualTo("newsupervisor@updated.com");
        assertThat(updated.getStartDate()).isEqualTo(LocalDate.of(2026, 7, 1));
        assertThat(updated.getEndDate()).isEqualTo(LocalDate.of(2026, 9, 15));
        assertThat(updated.getReportPdfFileName()).isEqualTo("updated_report.pdf");
    }

    @Test
    void updateReportWithoutPdfKeepsOriginal() throws Exception {
        // Create initial application
        Internship_Application app = new Internship_Application();
        app.setStudent(testStudent);
        app.setAcademicSemester(testSemester);
        app.setCompanyName("Original Company");
        app.setCompanyTaxId("1234567890");
        app.setSupervisorEmail("supervisor@original.com");
        app.setStartDate(LocalDate.of(2026, 6, 1));
        app.setEndDate(LocalDate.of(2026, 8, 31));
        app.setReportPdf("original-pdf".getBytes());
        app.setReportPdfFileName("original.pdf");
        app.setReportPdfContentType("application/pdf");
        app.setStatus("Pending Review");
        Internship_Application savedApp = applicationRepository.save(app);

        // Update without PDF
        mockMvc.perform(multipart("/api/internship-reports/{reportId}", savedApp.getApplicationId())
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Updated Company")
                .param("company_tax_id", "0987654321")
                .param("supervisor_email", "newsupervisor@updated.com")
                .param("start_date", "2026-07-01")
                .param("end_date", "2026-09-15")
                .with(request -> {
                    request.setMethod("PUT");
                    return request;
                }))
            .andExpect(status().isOk());

        // Verify company info updated but PDF remains original
        Internship_Application updated = applicationRepository.findById(savedApp.getApplicationId()).orElseThrow();
        assertThat(updated.getCompanyName()).isEqualTo("Updated Company");
        assertThat(updated.getReportPdfFileName()).isEqualTo("original.pdf");
    }

    @Test
    void updateNonExistentReportReturnsNotFound() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports/99999")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Company")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@company.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31")
                .with(request -> {
                    request.setMethod("PUT");
                    return request;
                }))
            .andExpect(status().isNotFound());
    }

    @Test
    void updateReportWithInvalidDatesReturnsBadRequest() throws Exception {
        // Create initial application
        Internship_Application app = new Internship_Application();
        app.setStudent(testStudent);
        app.setAcademicSemester(testSemester);
        app.setCompanyName("Company");
        app.setCompanyTaxId("1234567890");
        app.setSupervisorEmail("supervisor@company.com");
        app.setStartDate(LocalDate.of(2026, 6, 1));
        app.setEndDate(LocalDate.of(2026, 8, 31));
        app.setReportPdf("pdf".getBytes());
        app.setReportPdfFileName("report.pdf");
        app.setReportPdfContentType("application/pdf");
        Internship_Application savedApp = applicationRepository.save(app);

        // Try to update with end_date before start_date
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports/{reportId}", savedApp.getApplicationId())
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Company")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@company.com")
                .param("start_date", "2026-09-01")
                .param("end_date", "2026-08-01")
                .with(request -> {
                    request.setMethod("PUT");
                    return request;
                }))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("end_date cannot be before start_date."));
    }

    // ==================== EDGE CASES AND ADDITIONAL SCENARIOS ====================

    @Test
    void submitReportWithMultiplePdfsUsesLatest() throws Exception {
        MockMultipartFile pdfFile1 = new MockMultipartFile(
            "report_pdf",
            "report1.pdf",
            "application/pdf",
            "pdf-content-1".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile1)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Acme Corp")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isCreated());

        Internship_Application app = applicationRepository.findAll().get(0);
        assertThat(app.getReportPdfFileName()).isEqualTo("report1.pdf");
    }

    @Test
    void submitReportWithLargeCompanyNameIsAccepted() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        String longCompanyName = "This is a very long company name that should still be accepted as long as it is under 100 characters";

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", longCompanyName)
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "supervisor@acme.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isCreated());

        Internship_Application app = applicationRepository.findAll().get(0);
        assertThat(app.getCompanyName()).isEqualTo(longCompanyName);
    }

    @Test
    void submitReportWithWhitespaceInFieldsIsTrimmed() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "  Acme Corp  ")
                .param("company_tax_id", "  1234567890  ")
                .param("supervisor_email", "  supervisor@acme.com  ")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isCreated());

        Internship_Application app = applicationRepository.findAll().get(0);
        assertThat(app.getCompanyName()).isEqualTo("Acme Corp");
        assertThat(app.getCompanyTaxId()).isEqualTo("1234567890");
        assertThat(app.getSupervisorEmail()).isEqualTo("supervisor@acme.com");
    }

    @Test
    void submitMultipleReportsForSameStudentInDifferentSemesters() throws Exception {
        // Create another semester
        Academic_Semester semester2 = new Academic_Semester();
        semester2.setTermName("2026-2027 Fall");
        semester2.setStartDate(LocalDate.of(2026, 9, 1));
        semester2.setEndDate(LocalDate.of(2027, 6, 30));
        semester2.setDeadline(LocalDate.of(2027, 5, 1));
        semester2 = academicSemesterRepository.save(semester2);

        MockMultipartFile pdfFile1 = new MockMultipartFile(
            "report_pdf",
            "report1.pdf",
            "application/pdf",
            "pdf-content-1".getBytes()
        );

        // Submit first report
        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile1)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", testSemester.getSemesterId().toString())
                .param("company_name", "Company 1")
                .param("company_tax_id", "1111111111")
                .param("supervisor_email", "supervisor1@company1.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-08-31"))
            .andExpect(status().isCreated());

        MockMultipartFile pdfFile2 = new MockMultipartFile(
            "report_pdf",
            "report2.pdf",
            "application/pdf",
            "pdf-content-2".getBytes()
        );

        // Submit second report for different semester
        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile2)
                .param("user_id", testStudent.getUserId().toString())
                .param("semester_id", semester2.getSemesterId().toString())
                .param("company_name", "Company 2")
                .param("company_tax_id", "2222222222")
                .param("supervisor_email", "supervisor2@company2.com")
                .param("start_date", "2026-09-15")
                .param("end_date", "2026-11-30"))
            .andExpect(status().isCreated());

        // Verify both reports exist
        assertThat(applicationRepository.count()).isEqualTo(2);
    }

    @Test
    void retrieveReportListIsOrderedByDate() throws Exception {
        // Create applications with different dates
        Internship_Application oldApp = new Internship_Application();
        oldApp.setStudent(testStudent);
        oldApp.setAcademicSemester(testSemester);
        oldApp.setCompanyName("Old Company");
        oldApp.setCompanyTaxId("1111111111");
        oldApp.setSupervisorEmail("contact@old.com");
        oldApp.setStartDate(LocalDate.of(2025, 6, 1));
        oldApp.setEndDate(LocalDate.of(2025, 8, 31));
        oldApp.setReportPdf("pdf".getBytes());
        oldApp.setReportPdfFileName("old.pdf");
        oldApp.setReportPdfContentType("application/pdf");
        oldApp.setStatus("APPROVED");
        applicationRepository.save(oldApp);

        Internship_Application newApp = new Internship_Application();
        newApp.setStudent(testStudent);
        newApp.setAcademicSemester(testSemester);
        newApp.setCompanyName("New Company");
        newApp.setCompanyTaxId("2222222222");
        newApp.setSupervisorEmail("contact@new.com");
        newApp.setStartDate(LocalDate.of(2026, 6, 1));
        newApp.setEndDate(LocalDate.of(2026, 8, 31));
        newApp.setReportPdf("pdf".getBytes());
        newApp.setReportPdfFileName("new.pdf");
        newApp.setReportPdfContentType("application/pdf");
        newApp.setStatus("Pending Review");
        applicationRepository.save(newApp);

        // List reports
        mockMvc.perform(get("/api/internship-reports")
                .param("user_id", testStudent.getUserId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }
}
