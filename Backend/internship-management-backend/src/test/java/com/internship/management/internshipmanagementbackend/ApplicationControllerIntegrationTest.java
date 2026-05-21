package com.internship.management.internshipmanagementbackend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import com.internship.management.internshipmanagementbackend.model.Academic_Semester;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.AcademicSemesterRepository;
import com.internship.management.internshipmanagementbackend.repository.AssessmentRepository;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.repository.StudentRepository;
import com.internship.management.internshipmanagementbackend.repository.TokenAuthRepository;

@SpringBootTest
class ApplicationControllerIntegrationTest {

    private MockMvc mockMvc;

    @Autowired
    private InternshipApplicationRepository applicationRepository;

    @Autowired
    private AssessmentRepository assessmentRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AcademicSemesterRepository academicSemesterRepository;

    @Autowired
    private TokenAuthRepository tokenAuthRepository;

    @Autowired
    private WebApplicationContext webApplicationContext;

    private Student student;
    private Academic_Semester semester;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        student = createStudent("student1@example.com", "22000001");
        semester = createSemester("2025-2026 Spring");
    }

    @AfterEach
    void cleanUp() {
        assessmentRepository.deleteAll();
        tokenAuthRepository.deleteAll();
        applicationRepository.deleteAll();
        studentRepository.deleteAll();
        academicSemesterRepository.deleteAll();
    }

    @Test
    void createApplicationStoresPdfBlobAndReturnsCreatedResponse() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/applications")
                .file(pdfFile)
                .param("user_id", student.getUserId().toString())
                .param("semester_id", semester.getSemesterId().toString())
                .param("company_name", "Aselsan")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "mentor@aselsan.com")
                .param("start_date", "2026-07-01")
                .param("end_date", "2026-08-01"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.application_id").isNumber())
            .andExpect(jsonPath("$.status").value("Pending Review"))
            .andExpect(jsonPath("$.message").value("Application created successfully."));

        assertThat(applicationRepository.count()).isEqualTo(1);
        assertThat(tokenAuthRepository.count()).isEqualTo(1);

        Internship_Application application = applicationRepository.findAll().get(0);
        assertThat(application.getCompanyName()).isEqualTo("Aselsan");
        assertThat(application.getReportPdf()).isEqualTo("fake-pdf-content".getBytes());
        assertThat(application.getReportPdfFileName()).isEqualTo("report.pdf");
        assertThat(application.getReportPdfContentType()).isEqualTo("application/pdf");
    }

    @Test
    void createApplicationWithoutPdfReturnsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/applications")
                .param("user_id", student.getUserId().toString())
                .param("semester_id", semester.getSemesterId().toString())
                .param("company_name", "Aselsan")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "mentor@aselsan.com")
                .param("start_date", "2026-07-01")
                .param("end_date", "2026-08-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("report_pdf is required."));
    }

    @Test
    void createApplicationWithNonPdfReturnsBadRequest() throws Exception {
        MockMultipartFile textFile = new MockMultipartFile(
            "report_pdf",
            "report.txt",
            "text/plain",
            "not-a-pdf".getBytes()
        );

        mockMvc.perform(multipart("/api/applications")
                .file(textFile)
                .param("user_id", student.getUserId().toString())
                .param("semester_id", semester.getSemesterId().toString())
                .param("company_name", "Aselsan")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "mentor@aselsan.com")
                .param("start_date", "2026-07-01")
                .param("end_date", "2026-08-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Only PDF files are allowed."));
    }

    @Test
    void createApplicationWithMissingRequiredFieldReturnsBadRequest() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/applications")
                .file(pdfFile)
                .param("user_id", student.getUserId().toString())
                .param("semester_id", semester.getSemesterId().toString())
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "mentor@aselsan.com")
                .param("start_date", "2026-07-01")
                .param("end_date", "2026-08-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("company_name is required."));
    }

    @Test
    void createApplicationWithInvalidIdsReturnsBadRequest() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/applications")
                .file(pdfFile)
                .param("user_id", "9999")
                .param("semester_id", semester.getSemesterId().toString())
                .param("company_name", "Aselsan")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "mentor@aselsan.com")
                .param("start_date", "2026-07-01")
                .param("end_date", "2026-08-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Invalid user_id."));
    }

    @Test
    void updateApplicationWithoutNewPdfKeepsExistingBlob() throws Exception {
        Internship_Application application = createApplication("old-pdf".getBytes(), "old.pdf");

        mockMvc.perform(multipart("/api/applications/{applicationId}", application.getApplicationId())
                .param("user_id", student.getUserId().toString())
                .param("semester_id", semester.getSemesterId().toString())
                .param("company_name", "Tubitak")
                .param("company_tax_id", "9999999999")
                .param("supervisor_email", "new@tubitak.gov.tr")
                .param("start_date", "2026-07-10")
                .param("end_date", "2026-08-10")
                .with(request -> {
                    request.setMethod("PUT");
                    return request;
                }))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.application_id").value(application.getApplicationId()))
            .andExpect(jsonPath("$.message").value("Application updated successfully."));

        Internship_Application updated = applicationRepository.findById(application.getApplicationId()).orElseThrow();
        assertThat(updated.getCompanyName()).isEqualTo("Tubitak");
        assertThat(updated.getReportPdf()).isEqualTo("old-pdf".getBytes());
        assertThat(updated.getReportPdfFileName()).isEqualTo("old.pdf");
    }

    @Test
    void updateApplicationWithNewPdfReplacesBlob() throws Exception {
        Internship_Application application = createApplication("old-pdf".getBytes(), "old.pdf");
        MockMultipartFile newPdfFile = new MockMultipartFile(
            "report_pdf",
            "new-report.pdf",
            "application/pdf",
            "new-pdf".getBytes()
        );

        mockMvc.perform(multipart("/api/applications/{applicationId}", application.getApplicationId())
                .file(newPdfFile)
                .param("user_id", student.getUserId().toString())
                .param("semester_id", semester.getSemesterId().toString())
                .param("company_name", "Tubitak")
                .param("company_tax_id", "9999999999")
                .param("supervisor_email", "new@tubitak.gov.tr")
                .param("start_date", "2026-07-10")
                .param("end_date", "2026-08-10")
                .with(request -> {
                    request.setMethod("PUT");
                    return request;
                }))
            .andExpect(status().isOk());

        Internship_Application updated = applicationRepository.findById(application.getApplicationId()).orElseThrow();
        assertThat(updated.getReportPdf()).isEqualTo("new-pdf".getBytes());
        assertThat(updated.getReportPdfFileName()).isEqualTo("new-report.pdf");
    }

    @Test
    void listApplicationsReturnsOnlyRequestedStudentApplications() throws Exception {
        createApplication("first".getBytes(), "first.pdf");

        Student anotherStudent = createStudent("student2@example.com", "22000002");
        Internship_Application anotherApplication = new Internship_Application();
        anotherApplication.setStudent(anotherStudent);
        anotherApplication.setAcademicSemester(semester);
        anotherApplication.setCompanyName("Other Company");
        anotherApplication.setCompanyTaxId("1111111111");
        anotherApplication.setSupervisorEmail("other@example.com");
        anotherApplication.setStartDate(LocalDate.of(2026, 6, 1));
        anotherApplication.setEndDate(LocalDate.of(2026, 7, 1));
        anotherApplication.setReportPdf("other".getBytes());
        anotherApplication.setReportPdfFileName("other.pdf");
        anotherApplication.setReportPdfContentType("application/pdf");
        applicationRepository.save(anotherApplication);

        mockMvc.perform(get("/api/applications").param("user_id", student.getUserId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].company_name").value("Example Company"));
    }

    @Test
    void listApplicationsReturnsAllSemesterApplicationsWhenOnlySemesterIdGiven() throws Exception {
        createApplication("first".getBytes(), "first.pdf");

        Student anotherStudent = createStudent("student2@example.com", "22000002");
        Internship_Application sameSemesterApplication = new Internship_Application();
        sameSemesterApplication.setStudent(anotherStudent);
        sameSemesterApplication.setAcademicSemester(semester);
        sameSemesterApplication.setCompanyName("Same Semester Company");
        sameSemesterApplication.setCompanyTaxId("2222222222");
        sameSemesterApplication.setSupervisorEmail("same-semester@example.com");
        sameSemesterApplication.setStartDate(LocalDate.of(2026, 6, 10));
        sameSemesterApplication.setEndDate(LocalDate.of(2026, 7, 10));
        sameSemesterApplication.setReportPdf("same-semester".getBytes());
        sameSemesterApplication.setReportPdfFileName("same-semester.pdf");
        sameSemesterApplication.setReportPdfContentType("application/pdf");
        applicationRepository.save(sameSemesterApplication);

        Academic_Semester anotherSemester = createSemester("2026-2027 Fall");
        Internship_Application differentSemesterApplication = new Internship_Application();
        differentSemesterApplication.setStudent(anotherStudent);
        differentSemesterApplication.setAcademicSemester(anotherSemester);
        differentSemesterApplication.setCompanyName("Different Semester Company");
        differentSemesterApplication.setCompanyTaxId("3333333333");
        differentSemesterApplication.setSupervisorEmail("different-semester@example.com");
        differentSemesterApplication.setStartDate(LocalDate.of(2026, 10, 1));
        differentSemesterApplication.setEndDate(LocalDate.of(2026, 11, 1));
        differentSemesterApplication.setReportPdf("different-semester".getBytes());
        differentSemesterApplication.setReportPdfFileName("different-semester.pdf");
        differentSemesterApplication.setReportPdfContentType("application/pdf");
        applicationRepository.save(differentSemesterApplication);

        mockMvc.perform(get("/api/applications").param("semester_id", semester.getSemesterId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void listApplicationsWithoutAnyFilterReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/applications"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Either user_id or semester_id is required."));
    }

    @Test
    void getApplicationReturnsEditPayloadAndNotFoundWhenMissing() throws Exception {
        Internship_Application application = createApplication("blob".getBytes(), "blob.pdf");

        mockMvc.perform(get("/api/applications/{applicationId}", application.getApplicationId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.application_id").value(application.getApplicationId()))
            .andExpect(jsonPath("$.user_id").value(student.getUserId()))
            .andExpect(jsonPath("$.company_name").value("Example Company"))
            .andExpect(jsonPath("$.status").value("Pending Review"));

        mockMvc.perform(get("/api/applications/{applicationId}", 9999))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Application not found."));
    }

    @Test
    void downloadApplicationPdfReturnsStoredBlob() throws Exception {
        Internship_Application application = createApplication("pdf-bytes".getBytes(), "student-report.pdf");

        mockMvc.perform(get("/api/applications/{applicationId}/pdf", application.getApplicationId()))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "application/pdf"))
            .andExpect(header().string("Content-Disposition", "attachment; filename=\"student-report.pdf\""))
            .andExpect(content().bytes("pdf-bytes".getBytes()));
    }

    private Student createStudent(String email, String studentNo) {
        Student newStudent = new Student();
        newStudent.setEmail(email);
        newStudent.setPassword("secret");
        newStudent.setFirstName("Jane");
        newStudent.setLastName("Doe");
        newStudent.setStudentNo(studentNo);
        newStudent.setDepartment("Computer Engineering");
        newStudent.setYearOfEnrollment(2023);
        return studentRepository.save(newStudent);
    }

    private Academic_Semester createSemester(String termName) {
        Academic_Semester newSemester = new Academic_Semester();
        newSemester.setTermName(termName);
        newSemester.setActive(true);
        newSemester.setStartDate(LocalDate.of(2026, 6, 1));
        newSemester.setEndDate(LocalDate.of(2026, 9, 1));
        newSemester.setDeadline(LocalDate.of(2026, 9, 15));
        return academicSemesterRepository.save(newSemester);
    }

    private Internship_Application createApplication(byte[] pdfBytes, String fileName) {
        Internship_Application application = new Internship_Application();
        application.setStudent(student);
        application.setAcademicSemester(semester);
        application.setCompanyName("Example Company");
        application.setCompanyTaxId("1234567890");
        application.setSupervisorEmail("mentor@example.com");
        application.setStartDate(LocalDate.of(2026, 7, 1));
        application.setEndDate(LocalDate.of(2026, 8, 1));
        application.setReportPdf(pdfBytes);
        application.setReportPdfFileName(fileName);
        application.setReportPdfContentType("application/pdf");
        return applicationRepository.save(application);
    }
}
