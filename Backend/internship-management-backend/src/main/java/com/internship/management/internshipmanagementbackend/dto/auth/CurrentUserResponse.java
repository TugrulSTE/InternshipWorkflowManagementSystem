package com.internship.management.internshipmanagementbackend.dto.auth;

import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.model.User;
import com.internship.management.internshipmanagementbackend.model.UserRole;

public record CurrentUserResponse(
	Long userId,
	String email,
	String firstName,
	String lastName,
	String studentNo,
	UserRole role,
	Boolean eligibleForInternship
) {
	public static CurrentUserResponse from(User user, UserRole role) {
		Student student = user instanceof Student s ? s : null;
		Boolean eligible = student != null ? student.isEligibleForInternship() : null;
		return new CurrentUserResponse(
			user.getUserId(),
			user.getEmail(),
			user.getFirstName(),
			user.getLastName(),
			student != null ? student.getStudentNo() : null,
			role,
			eligible
		);
	}
}
