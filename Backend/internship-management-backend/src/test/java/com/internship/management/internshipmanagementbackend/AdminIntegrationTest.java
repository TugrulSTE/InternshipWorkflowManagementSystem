package com.internship.management.internshipmanagementbackend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;

import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.internship.management.internshipmanagementbackend.model.Academic_Semester;
import com.internship.management.internshipmanagementbackend.model.Admin;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.model.UserRole;
import com.internship.management.internshipmanagementbackend.repository.AcademicSemesterRepository;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.repository.StudentRepository;
import com.internship.management.internshipmanagementbackend.security.JwtService;

@SpringBootTest
public class AdminIntegrationTest {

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
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
            .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity())
            .build();
        applicationRepository.deleteAll();
        studentRepository.deleteAll();
        academicSemesterRepository.deleteAll();
    }

    @Test
    void adminCanImportStudentsFromExcel() throws Exception {
        // build simple xlsx in-memory
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("Sheet1");
            var header = sheet.createRow(0);
            String[] headers = {"Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not", "Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi"};
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);

            var row = sheet.createRow(1);
            row.createCell(0).setCellValue("22000010");
            row.createCell(1).setCellValue("active");
            row.createCell(2).setCellValue("Test");
            row.createCell(3).setCellValue("Student");
            row.createCell(4).setCellValue("Engineering");
            row.createCell(5).setCellValue("Computer Science");
            row.createCell(9).setCellValue("student-import@example.com");
            row.createCell(12).setCellValue(LocalDate.of(2023, 9, 1).toString());

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            byte[] bytes = out.toByteArray();

            MockMultipartFile file = new MockMultipartFile(
                "file",
                "students.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                bytes
            );

            mockMvc.perform(multipart("/api/admin/students/import")
                    .file(file)
                    .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdCount").value(1));

            assertThat(studentRepository.findAll()).hasSize(1);
            Student saved = studentRepository.findAll().get(0);
            assertThat(saved.getEmail()).isEqualTo("student-import@example.com");
            assertThat(saved.getStudentNo()).isEqualTo("22000010");
        }
    }

    @Test
    void adminCanCreateApplicationForStudent() throws Exception {
        // prepare student and semester
        Student student = new Student();
        student.setEmail("createapp@example.com");
        student.setFirstName("Create");
        student.setLastName("App");
        student.setStudentNo("22000011");
        student.setDepartment("CS");
        student.setYearOfEnrollment(2023);
        student.setPassword("password");
        studentRepository.save(student);

        Academic_Semester semester = new Academic_Semester();
        semester.setTermName("2025-2026 Spring");
        semester.setStartDate(LocalDate.of(2025, 9, 1));
        semester.setEndDate(LocalDate.of(2026, 6, 30));
        semester.setDeadline(LocalDate.of(2026, 5, 1));
        academicSemesterRepository.save(semester);

        // use security test support to set an authenticated user with ADMIN role
        MockMultipartFile pdf = new MockMultipartFile(
            "report_pdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/admin/applications")
                .file(pdf)
                .param("user_id", student.getUserId().toString())
                .param("semester_id", semester.getSemesterId().toString())
                .param("company_name", "Acme")
                .param("company_tax_id", "1234567890")
                .param("supervisor_email", "mentor@acme.com")
                .param("start_date", "2026-06-01")
                .param("end_date", "2026-07-01")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.application_id").isNumber());

        assertThat(applicationRepository.count()).isEqualTo(1);
    }
}





