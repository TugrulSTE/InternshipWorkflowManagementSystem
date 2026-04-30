package com.internship.management.internshipmanagementbackend.validation;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.service.SystemRuleService;

/**
 * Rule Engine: Staj başvurusunu otomatik olarak doğrular
 */
@Component
public class InternshipValidationRuleEngine {

	private final InternshipApplicationRepository applicationRepository;
	private final SystemRuleService systemRuleService;

	public InternshipValidationRuleEngine(
			InternshipApplicationRepository applicationRepository,
			SystemRuleService systemRuleService) {
		this.applicationRepository = applicationRepository;
		this.systemRuleService = systemRuleService;
	}

	/**
	 * Tüm doğrulama kurallarını çalıştırır
	 * @return ValidationResult (başarılı/başarısız + hata mesajları)
	 */
	public ValidationResult validateApplication(Internship_Application application) {
		List<String> errors = new ArrayList<>();

		// Kural 1: Minimum çalışma günü
		if (!validateMinimumWorkingDays(application)) {
			errors.add("Staj süresi belirlenen minimum çalışma gününden az olamaz.");
		}

		// Kural 2: 1. yılda staj yok
		if (!validateNoInternshipInFirstYear(application)) {
			errors.add("Birinci yılda staj yapılamaz.");
		}

		// Kural 3: Katılım kuralı
		if (!validateAttendancePercentage(application)) {
			errors.add("Staj katılım oranı belirlenen minimum değerin altındadır.");
		}

		// Kural 4: Aynı kuruluşta iki staj yok
		if (!validateNoDuplicateInternship(application)) {
			errors.add("Aynı kuruluşta birden fazla staj yapılamaz.");
		}

		boolean isValid = errors.isEmpty();
		return new ValidationResult(isValid, errors);
	}

	/**
	 * Kural 1: Minimum 20 çalışma günü (Pazarlar ve resmi tatiller hariç)
	 */
	private boolean validateMinimumWorkingDays(Internship_Application application) {
		LocalDate startDate = application.getStartDate();
		LocalDate endDate = application.getEndDate();

		// Basit hesaplama: Toplam gün - Hafta sonları
		long totalDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
		int weekendDays = countWeekends(startDate, endDate);
		int workingDays = (int) (totalDays - weekendDays);

		// Dinamik kuraldan al
		int requiredMinDays = systemRuleService.getRules().getMinDays();

		// Minimum çalışma günü kontrolü
		return workingDays >= requiredMinDays;
	}

	/**
	 * Hafta sonu günlerini sayar
	 */
	private int countWeekends(LocalDate startDate, LocalDate endDate) {
		int weekends = 0;
		LocalDate current = startDate;

		while (!current.isAfter(endDate)) {
			int dayOfWeek = current.getDayOfWeek().getValue();
			if (dayOfWeek == 6 || dayOfWeek == 7) { // Cumartesi=6, Pazar=7
				weekends++;
			}
			current = current.plusDays(1);
		}

		return weekends;
	}

	private boolean validateNoInternshipInFirstYear(Internship_Application application) {
		Boolean allowFirstYear = systemRuleService.getRules().getAllowFirstYearInternship();
		if (Boolean.TRUE.equals(allowFirstYear)) {
			return true;
		}

		int enrollmentYear = application.getStudent().getYearOfEnrollment();
		int currentYear = LocalDate.now().getYear();

		// Öğrenci kaç yılda (1. yıl = 0 yıl fark, 2. yıl = 1 yıl fark)
		int studentYear = currentYear - enrollmentYear;

		// 2. yıldan itibaren (studentYear >= 1)
		return studentYear >= 1;
	}

	private boolean validateAttendancePercentage(Internship_Application application) {
		// Başvurudan gelen attendancePercentage değeri (eğer null ise 0 kabul edelim)
		double attendancePercentage = application.getAttendancePercentage() != null ? application.getAttendancePercentage() : 0.0;
		
		// Admin panelinden ayarlanan minimum katılım oranı
		double requiredPercentage = systemRuleService.getRules().getMinAttendancePercentage();

		return attendancePercentage >= requiredPercentage;
	}

	/**
	 * Kural 4: Aynı kuruluşta iki staj yok
	 * Bir öğrenci aynı şirkette sadece bir kez staj yapabilir
	 */
	private boolean validateNoDuplicateInternship(Internship_Application application) {
		Boolean allowSameCompany = systemRuleService.getRules().getAllowSameCompany();
		if (Boolean.TRUE.equals(allowSameCompany)) {
			return true; // Kurallarda izin veriliyorsa direkt geçer
		}

		Long studentId = application.getStudent().getUserId();
		String companyTaxId = application.getCompanyTaxId();

		// Aynı öğrenci ve aynı şirket kombinasyonu kontrol et
		// APPROVED veya COMPLETED statüsünde diğer başvurular
		List<Internship_Application> existingApplications = 
			applicationRepository.findByStudentUserIdAndCompanyTaxIdAndStatusIn(
				studentId, 
				companyTaxId, 
				List.of("APPROVED", "COMPLETED")
			);

		// Eğer başka başvuru var ise hata
		return existingApplications.isEmpty();
	}
}

