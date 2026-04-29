package com.internship.management.internshipmanagementbackend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.internship.management.internshipmanagementbackend.model.Student;

public interface StudentRepository extends JpaRepository<Student, Long> {

	java.util.Optional<Student> findByStudentNo(String studentNo);

	boolean existsByStudentNo(String studentNo);
}
