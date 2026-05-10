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
@Table(name = "faqs")
public class Faq {

	/*
	 * JPA entity stored in the MySQL `faqs` table.
	 * Hibernate creates/updates this table because ddl-auto=update is enabled.
	 * Each row is one FAQ entry managed by admins and viewed by logged-in users.
	 */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// The question shown in the FAQ list.
	@Column(nullable = false, length = 500)
	private String question;

	// The answer revealed when the user opens a FAQ item.
	@Column(nullable = false, length = 2000)
	private String answer;
}
