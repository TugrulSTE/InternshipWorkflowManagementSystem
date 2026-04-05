package com.internship.management.internshipmanagementbackend.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.internship.management.internshipmanagementbackend.model.InternshipReportSubmission;
import com.internship.management.internshipmanagementbackend.repository.InternshipReportSubmissionRepository;

@Service
public class InternshipReportSubmissionService {

    private final InternshipReportSubmissionRepository submissionRepository;
    private final Path uploadPath;

    public InternshipReportSubmissionService(
        InternshipReportSubmissionRepository submissionRepository,
        @Value("${app.upload.dir}") String uploadDir
    ) {
        this.submissionRepository = submissionRepository;
        this.uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public InternshipReportSubmission createSubmission(
        String studentName,
        String studentClass,
        String studentNumber,
        String companyName,
        String companyAddress,
        String reportDetails,
        MultipartFile reportPdf
    ) {
        validateRequiredText("studentName", studentName);
        validateRequiredText("studentClass", studentClass);
        validateRequiredText("studentNumber", studentNumber);
        validateRequiredText("companyName", companyName);
        validateRequiredText("companyAddress", companyAddress);
        validatePdf(reportPdf);

        try {
            Files.createDirectories(uploadPath);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to prepare the upload directory.", exception);
        }

        String originalFileName = sanitizeOriginalFileName(reportPdf.getOriginalFilename());
        String storedFileName = UUID.randomUUID() + "-" + originalFileName;
        Path storedFilePath = uploadPath.resolve(storedFileName).normalize();

        try {
            Files.copy(reportPdf.getInputStream(), storedFilePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to store the uploaded PDF.", exception);
        }

        InternshipReportSubmission submission = new InternshipReportSubmission();
        submission.setStudentName(studentName.trim());
        submission.setStudentClass(studentClass.trim());
        submission.setStudentNumber(studentNumber.trim());
        submission.setCompanyName(companyName.trim());
        submission.setCompanyAddress(companyAddress.trim());
        submission.setReportDetails(normalizeOptionalText(reportDetails));
        submission.setOriginalFileName(originalFileName);
        submission.setStoredFileName(storedFileName);
        submission.setFilePath(storedFilePath.toString());

        try {
            return submissionRepository.save(submission);
        } catch (RuntimeException exception) {
            deleteStoredFileQuietly(storedFilePath);
            throw exception;
        }
    }

    private void validateRequiredText(String fieldName, String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }

    private void validatePdf(MultipartFile reportPdf) {
        if (reportPdf == null || reportPdf.isEmpty()) {
            throw new IllegalArgumentException("reportPdf is required.");
        }

        String originalFileName = reportPdf.getOriginalFilename();
        if (!StringUtils.hasText(originalFileName) || !originalFileName.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF files are allowed.");
        }

        String contentType = reportPdf.getContentType();
        if (StringUtils.hasText(contentType) && !"application/pdf".equalsIgnoreCase(contentType)) {
            throw new IllegalArgumentException("Only PDF files are allowed.");
        }
    }

    private String sanitizeOriginalFileName(String originalFileName) {
        String fileName = StringUtils.getFilename(originalFileName).trim();
        String sanitized = fileName.replaceAll("[^A-Za-z0-9._-]", "_");
        if (!sanitized.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF files are allowed.");
        }
        return sanitized;
    }

    private String normalizeOptionalText(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private void deleteStoredFileQuietly(Path storedFilePath) {
        try {
            Files.deleteIfExists(storedFilePath);
        } catch (IOException ignored) {
            // The database save failure is the main error to surface.
        }
    }
}
