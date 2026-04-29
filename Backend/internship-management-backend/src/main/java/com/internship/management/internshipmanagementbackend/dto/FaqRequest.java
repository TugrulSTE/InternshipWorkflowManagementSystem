package com.internship.management.internshipmanagementbackend.dto;

/*
 * Request DTO for FAQ create/update.
 * Angular sends this JSON body to POST /api/faqs and PUT /api/faqs/{id}.
 * The id is not included here because new records get an id from MySQL,
 * and updates take the id from the URL path.
 */
public record FaqRequest(
	String question,
	String answer
) {
}
