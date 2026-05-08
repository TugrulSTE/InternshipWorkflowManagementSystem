package com.internship.management.internshipmanagementbackend.dto;

/*
 * Response DTO returned to the frontend.
 * It hides database/entity details and sends only the fields the UI needs:
 * id for edit/delete actions, plus question and answer for display.
 */
public record FaqResponse(
	Long id,
	String question,
	String answer
) {
}
