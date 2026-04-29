package com.internship.management.internshipmanagementbackend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.internship.management.internshipmanagementbackend.model.Faq;

/*
 * Database access layer for FAQ records.
 * Extending JpaRepository automatically provides methods like:
 * findAll, findById, save, delete, and count.
 */
public interface FaqRepository extends JpaRepository<Faq, Long> {
}
