package com.internship.management.internshipmanagementbackend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.internship.management.internshipmanagementbackend.model.SystemRule;

@Repository
public interface SystemRuleRepository extends JpaRepository<SystemRule, Long> {
}
