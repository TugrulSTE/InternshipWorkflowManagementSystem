package com.internship.management.internshipmanagementbackend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.time.LocalDate;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.internship.management.internshipmanagementbackend.model.Academic_Semester;
import com.internship.management.internshipmanagementbackend.model.Assessment;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Notification;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.AcademicSemesterRepository;
import com.internship.management.internshipmanagementbackend.repository.AssessmentRepository;
import com.internship.management.internshipmanagementbackend.repository.CompanyEvaluationRepository;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.repository.NotificationRepository;
import com.internship.management.internshipmanagementbackend.repository.TokenAuthRepository;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;

@SpringBootTest
class AssessmentControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @Autowired
    private InternshipApplicationRepository applicationRepository;

    @Autowired
    private AssessmentRepository assessmentRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private TokenAuthRepository tokenAuthRepository;

    @Autowired
    private CompanyEvaluationRepository companyEvaluationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AcademicSemesterRepository academicSemesterRepository;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        companyEvaluationRepository.deleteAll();
        tokenAuthRepository.deleteAll();
        notificationRepository.deleteAll();
        assessmentRepository.deleteAll();
        applicationRepository.deleteAll();
        userRepository.deleteAll();
        academicSemesterRepository.deleteAll();
    }

    @Test
    void createAndValidateAssessment_successCase() throws Exception {
        Student s = new Student();
        s.setEmail("assess@example.com");
        s.setPassword("pw");
        s.setFirstName("A");
        s.setLastName("B");
        s.setStudentNo("88000001");
        s.setDepartment("Computer Engineering");
        s.setYearOfEnrollment(LocalDate.now().getYear() - 2); // ensure not first year
        s.setEligibleForInternship(true);
        s = userRepository.save(s);

        Academic_Semester sem = new Academic_Semester();
        sem.setTermName("2026-2027 Test");
        sem.setStartDate(LocalDate.of(2026, 6, 1));
        sem.setEndDate(LocalDate.of(2026, 12, 31));
        sem.setDeadline(LocalDate.of(2027, 1, 1));
        sem = academicSemesterRepository.save(sem);

        Internship_Application app = new Internship_Application();
        app.setStudent(s);
        app.setAcademicSemester(sem);
        app.setCompanyName("Good Co");
        app.setCompanyTaxId("9999999999");
        app.setSupervisorEmail("sup@good.co");
        app.setStartDate(LocalDate.of(2026, 6, 1));
        app.setEndDate(LocalDate.of(2026, 7, 31)); // ensures many working days
        app.setReportPdf("pdf".getBytes());
        app.setReportPdfFileName("r.pdf");
        app.setReportPdfContentType("application/pdf");
        app.setAttendancePercentage(100.0);
        app.setStatus("SUBMITTED");
        app = applicationRepository.save(app);

        // Call create and validate
        mockMvc.perform(post("/api/assessments/create/{applicationId}", app.getApplicationId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andReturn();

        // verify DB state
        Assessment a = assessmentRepository.findByApplicationApplicationId(app.getApplicationId()).orElseThrow();
        assertThat(a.getIsAutomaticallyValidated()).isTrue();
        Internship_Application updated = applicationRepository.findById(app.getApplicationId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo("AUTOMATICALLY_VALIDATED");
    }

    @Test
    void createAndValidateAssessment_failureCase() throws Exception {
        Student s = new Student();
        s.setEmail("assess2@example.com");
        s.setPassword("pw");
        s.setFirstName("A");
        s.setLastName("B");
        s.setStudentNo("88000002");
        s.setDepartment("Computer Engineering");
        s.setYearOfEnrollment(LocalDate.now().getYear() - 2);
        s.setEligibleForInternship(true);
        s = userRepository.save(s);

        Academic_Semester sem = new Academic_Semester();
        sem.setTermName("2026-2027 Test2");
        sem.setStartDate(LocalDate.of(2026, 6, 1));
        sem.setEndDate(LocalDate.of(2026, 12, 31));
        sem.setDeadline(LocalDate.of(2027, 1, 1));
        sem = academicSemesterRepository.save(sem);

        Internship_Application app = new Internship_Application();
        app.setStudent(s);
        app.setAcademicSemester(sem);
        app.setCompanyName("Bad Co");
        app.setCompanyTaxId("8888888888");
        app.setSupervisorEmail("sup@bad.co");
        app.setStartDate(LocalDate.of(2026, 6, 1));
        app.setEndDate(LocalDate.of(2026, 6, 5)); // too short
        app.setReportPdf("pdf".getBytes());
        app.setReportPdfFileName("r.pdf");
        app.setReportPdfContentType("application/pdf");
        app.setAttendancePercentage(10.0); // below threshold
        app.setStatus("SUBMITTED");
        app = applicationRepository.save(app);

        mockMvc.perform(post("/api/assessments/create/{applicationId}", app.getApplicationId()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_FAILED"))
            .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void approveAssessment_updatesStatus_and_createsNotification() throws Exception {
        Student s = new Student();
        s.setEmail("assess3@example.com");
        s.setPassword("pw");
        s.setFirstName("A");
        s.setLastName("B");
        s.setStudentNo("88000003");
        s.setDepartment("Computer Engineering");
        s.setYearOfEnrollment(LocalDate.now().getYear() - 2);
        s.setEligibleForInternship(true);
        s = userRepository.save(s);

        Academic_Semester sem = new Academic_Semester();
        sem.setTermName("2026-2027 Test3");
        sem.setStartDate(LocalDate.of(2026, 6, 1));
        sem.setEndDate(LocalDate.of(2026, 12, 31));
        sem.setDeadline(LocalDate.of(2027, 1, 1));
        sem = academicSemesterRepository.save(sem);

        Internship_Application app = new Internship_Application();
        app.setStudent(s);
        app.setAcademicSemester(sem);
        app.setCompanyName("Approve Co");
        app.setCompanyTaxId("7777777777");
        app.setSupervisorEmail("sup@approve.co");
        app.setStartDate(LocalDate.of(2026, 6, 1));
        app.setEndDate(LocalDate.of(2026, 7, 31));
        app.setReportPdf("pdf".getBytes());
        app.setReportPdfFileName("r.pdf");
        app.setReportPdfContentType("application/pdf");
        app.setAttendancePercentage(100.0);
        app.setStatus("SUBMITTED");
        app = applicationRepository.save(app);

        // create assessment via API (automatic validation)
        mockMvc.perform(post("/api/assessments/create/{applicationId}", app.getApplicationId()))
            .andExpect(status().isOk())
            .andReturn();

        Assessment a = assessmentRepository.findByApplicationApplicationId(app.getApplicationId()).orElseThrow();

        String body = "{\"coordinatorComment\": \"Looks good\"}";

        MvcResult approveResult = mockMvc.perform(put("/api/assessments/{assessmentId}/approve?coordinatorId=1", a.getAssessmentId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").exists())
            .andExpect(jsonPath("$.assessment.assessmentId").value(a.getAssessmentId()))
            .andExpect(jsonPath("$.supervisor_link").exists())
            .andExpect(jsonPath("$.supervisor_token_expires_at").exists())
            .andExpect(jsonPath("$.dev_verification_code").exists())
            .andReturn();

        Assessment updated = assessmentRepository.findById(a.getAssessmentId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo("APPROVED");

        Internship_Application updatedApp = applicationRepository.findById(app.getApplicationId()).orElseThrow();
        assertThat(updatedApp.getStatus()).isEqualTo("APPROVED");

        // notification created
        Thread.sleep(50); // give tiny time for save
        java.util.List<Notification> notes = notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(s.getUserId());
        assertThat(notes).isNotEmpty();
        assertThat(notes.get(0).getNotificationType()).isEqualTo("APPROVED");

        assertThat(tokenAuthRepository.count()).isEqualTo(1);
        String supervisorLink = JsonPath.read(approveResult.getResponse().getContentAsString(), "$.supervisor_link");
        String supervisorToken = tokenFromSupervisorLink(supervisorLink);

        mockMvc.perform(get("/api/supervisor/verify-token").param("token", supervisorToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.application_id").value(app.getApplicationId()))
            .andExpect(jsonPath("$.student_name").value("A B"))
            .andExpect(jsonPath("$.student_no").value("88000003"))
            .andExpect(jsonPath("$.student_department").value("Computer Engineering"))
            .andExpect(jsonPath("$.company_name").value("Approve Co"))
            .andExpect(jsonPath("$.supervisor_email").value("sup@approve.co"))
            .andExpect(jsonPath("$.status").value("APPROVED"));

        MvcResult codeResult = mockMvc.perform(post("/api/supervisor/request-code")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + supervisorToken + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.supervisor_email").value("sup@approve.co"))
            .andExpect(jsonPath("$.code_expires_at").exists())
            .andExpect(jsonPath("$.dev_verification_code").exists())
            .andReturn();

        String verificationCode = JsonPath.read(codeResult.getResponse().getContentAsString(), "$.dev_verification_code");

        MvcResult verifyCodeResult = mockMvc.perform(post("/api/supervisor/verify-code")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + supervisorToken + "\",\"verification_code\":\"" + verificationCode + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.supervisor_access_token").exists())
            .andExpect(jsonPath("$.access_token_expires_at").exists())
            .andExpect(jsonPath("$.internship.application_id").value(app.getApplicationId()))
            .andExpect(jsonPath("$.internship.company_name").value("Approve Co"))
            .andReturn();

        String supervisorAccessToken = JsonPath.read(
            verifyCodeResult.getResponse().getContentAsString(),
            "$.supervisor_access_token"
        );

        mockMvc.perform(get("/api/supervisor/documents")
                .param("supervisor_access_token", supervisorAccessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.application_id").value(app.getApplicationId()))
            .andExpect(jsonPath("$.document_status").value("NOT_STARTED"))
            .andExpect(jsonPath("$.grade").doesNotExist());

        String draftBody = """
            {
              "supervisor_access_token": "%s",
              "engineer_name": "Company Engineer",
              "engineer_profession": "Software Engineer",
              "engineer_department": "Platform",
              "supervisor_department": "Engineering",
              "grade": 95,
              "absent_days": 1,
              "company_comment": "Successful internship draft."
            }
            """.formatted(supervisorAccessToken);

        mockMvc.perform(post("/api/supervisor/documents/draft")
                .contentType(MediaType.APPLICATION_JSON)
                .content(draftBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.application_id").value(app.getApplicationId()))
            .andExpect(jsonPath("$.engineer_name").value("Company Engineer"))
            .andExpect(jsonPath("$.engineer_profession").value("Software Engineer"))
            .andExpect(jsonPath("$.engineer_department").value("Platform"))
            .andExpect(jsonPath("$.supervisor_department").value("Engineering"))
            .andExpect(jsonPath("$.grade").value(95))
            .andExpect(jsonPath("$.absent_days").value(1))
            .andExpect(jsonPath("$.company_comment").value("Successful internship draft."))
            .andExpect(jsonPath("$.document_status").value("DRAFT"))
            .andExpect(jsonPath("$.draft_saved_at").exists());

        var savedToken = tokenAuthRepository.findAll().get(0);
        assertThat(savedToken.getVerifiedAt()).isNotNull();
        assertThat(savedToken.getSupervisorAccessTokenHash()).isNotBlank();
        assertThat(savedToken.getSupervisorAccessTokenExpiresAt()).isNotNull();
        assertThat(savedToken.isUsed()).isFalse();

        var savedDraft = companyEvaluationRepository.findByApplicationApplicationId(app.getApplicationId()).orElseThrow();
        assertThat(savedDraft.getGrade()).isEqualTo(95);
        assertThat(savedDraft.getAbsentDays()).isEqualTo(1);
        assertThat(savedDraft.getDocumentStatus()).isEqualTo("DRAFT");
        assertThat(savedDraft.getDraftSavedAt()).isNotNull();
    }

    private String tokenFromSupervisorLink(String supervisorLink) {
        String query = URI.create(supervisorLink).getQuery();
        return query.substring("token=".length());
    }

}

