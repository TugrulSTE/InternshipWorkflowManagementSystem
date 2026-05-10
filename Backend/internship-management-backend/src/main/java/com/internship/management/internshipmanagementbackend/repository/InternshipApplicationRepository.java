package com.internship.management.internshipmanagementbackend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.internship.management.internshipmanagementbackend.model.Internship_Application;

public interface InternshipApplicationRepository extends JpaRepository<Internship_Application, Long> {

    List<Internship_Application> findByStudent_UserIdOrderByApplicationIdDesc(Long userId);

    List<Internship_Application> findByAcademicSemester_SemesterIdOrderByApplicationIdDesc(Long semesterId);

    // Kural 4: Aynı öğrenci ve şirket kombinasyonu kontrol
    List<Internship_Application> findByStudentUserIdAndCompanyTaxIdAndStatusIn(Long studentId, String companyTaxId, List<String> statuses);
}
