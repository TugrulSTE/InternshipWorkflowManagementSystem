package com.internship.management.internshipmanagementbackend.validation;

import java.util.List;

import lombok.Getter;

/**
 * Doğrulama sonuçlarını temsil eden class
 */
@Getter
public class ValidationResult {
	private final boolean isValid;
	private final List<String> errors;

	public ValidationResult(boolean isValid, List<String> errors) {
		this.isValid = isValid;
		this.errors = errors;
	}

	/**
	 * Hata mesajlarını virgülle ayrılmış string olarak döndür
	 */
	public String getErrorsAsString() {
		return String.join(", ", errors);
	}
}

