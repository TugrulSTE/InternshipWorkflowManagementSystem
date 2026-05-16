package com.internship.management.internshipmanagementbackend.dto;

import java.time.Instant;

public record SupervisorDocumentDraftResponse(
	Long application_id,
	String student_name,
	String student_no,
	String student_department,
	String company_name,
	String supervisor_email,
	String engineer_name,
	String engineer_profession,
	String engineer_department,
	String supervisor_department,
	Integer grade,
	Integer absent_days,
	String company_comment,
	String document_status,
	Instant draft_saved_at
) {
}
