package com.internship.management.internshipmanagementbackend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.internship.management.internshipmanagementbackend.model.Company_Evaluation;

public interface CompanyEvaluationRepository extends JpaRepository<Company_Evaluation, Long> {

	Optional<Company_Evaluation> findByApplicationApplicationId(Long applicationId);
}
