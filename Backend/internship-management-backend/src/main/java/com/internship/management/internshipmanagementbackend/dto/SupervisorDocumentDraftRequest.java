package com.internship.management.internshipmanagementbackend.dto;

public record SupervisorDocumentDraftRequest(
	String supervisor_access_token,
	String engineer_name,
	String engineer_profession,
	String engineer_department,
	String supervisor_department,
	Integer grade,
	Integer absent_days,
	String company_comment
) {
}
