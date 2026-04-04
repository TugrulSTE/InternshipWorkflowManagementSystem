package com.internship.management.internshipmanagementbackend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.internship.management.internshipmanagementbackend.model.InternshipReportSubmission;

public interface InternshipReportSubmissionRepository extends JpaRepository<InternshipReportSubmission, Long> {
}
