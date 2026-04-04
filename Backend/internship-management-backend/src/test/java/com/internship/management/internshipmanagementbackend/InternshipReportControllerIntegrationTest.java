package com.internship.management.internshipmanagementbackend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.MockMvc;

import com.internship.management.internshipmanagementbackend.repository.InternshipReportSubmissionRepository;

@SpringBootTest
class InternshipReportControllerIntegrationTest {

    private static final Path TEST_UPLOAD_PATH = Paths.get("target", "test-uploads");

    private MockMvc mockMvc;

    @Autowired
    private InternshipReportSubmissionRepository submissionRepository;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @AfterEach
    void cleanUp() throws IOException {
        submissionRepository.deleteAll();

        if (Files.exists(TEST_UPLOAD_PATH)) {
            try (var paths = Files.walk(TEST_UPLOAD_PATH)) {
                paths.sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(file -> {
                        if (!file.delete() && file.exists()) {
                            throw new IllegalStateException("Failed to clean test upload directory.");
                        }
                    });
            }
        }
    }

    @Test
    void createSubmissionStoresFileAndMetadata() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
            "reportPdf",
            "report.pdf",
            "application/pdf",
            "fake-pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(pdfFile)
                .param("studentName", "Jane Doe")
                .param("studentClass", "4")
                .param("studentNumber", "22000001")
                .param("companyName", "Example Company")
                .param("companyAddress", "Ankara")
                .param("reportDetails", "Completed backend internship"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.status").value("SUBMITTED"))
            .andExpect(jsonPath("$.message").value("Internship report submitted successfully."));

        assertThat(submissionRepository.count()).isEqualTo(1);

        var submission = submissionRepository.findAll().get(0);
        assertThat(submission.getStudentName()).isEqualTo("Jane Doe");
        assertThat(submission.getReportDetails()).isEqualTo("Completed backend internship");
        assertThat(submission.getCreatedAt()).isNotNull();
        assertThat(Files.exists(Path.of(submission.getFilePath()))).isTrue();
    }

    @Test
    void createSubmissionRejectsNonPdfUpload() throws Exception {
        MockMultipartFile textFile = new MockMultipartFile(
            "reportPdf",
            "report.txt",
            "text/plain",
            "not-a-pdf".getBytes()
        );

        mockMvc.perform(multipart("/api/internship-reports")
                .file(textFile)
                .param("studentName", "Jane Doe")
                .param("studentClass", "4")
                .param("studentNumber", "22000001")
                .param("companyName", "Example Company")
                .param("companyAddress", "Ankara"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Only PDF files are allowed."));

        assertThat(submissionRepository.count()).isZero();
        assertThat(Files.notExists(TEST_UPLOAD_PATH) || isDirectoryEmpty(TEST_UPLOAD_PATH)).isTrue();
    }

    private boolean isDirectoryEmpty(Path directory) throws IOException {
        try (var files = Files.list(directory)) {
            return files.findAny().isEmpty();
        }
    }
}
