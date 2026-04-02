package com.internship.management.internshipmanagementbackend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "academic_semesters")
public class Academic_Semester {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "semester_id")
	private Long semesterId;

	@Column(name = "term_name", nullable = false, length = 50)
	private String termName;

	@Column(name = "is_active", nullable = false)
	private boolean active;
}
