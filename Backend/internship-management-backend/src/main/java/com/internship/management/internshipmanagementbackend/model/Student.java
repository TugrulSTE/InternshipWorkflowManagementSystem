package com.internship.management.internshipmanagementbackend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "students")
@PrimaryKeyJoinColumn(name = "user_id")
public class Student extends User {

	@Column(name = "student_no", nullable = false, unique = true)
	private String studentNo;

	@Column(nullable = false, length = 50)
	private String department;

	@Column(name = "year_of_enrollment", nullable = false)
	private Integer yearOfEnrollment; // 2022, 2023, 2024 etc.

	@Column(name = "eligible_for_internship", nullable = false, columnDefinition = "boolean default true")
	private boolean eligibleForInternship = true;
}
