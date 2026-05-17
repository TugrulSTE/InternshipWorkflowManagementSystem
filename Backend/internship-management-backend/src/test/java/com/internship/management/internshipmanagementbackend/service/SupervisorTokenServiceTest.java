package com.internship.management.internshipmanagementbackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.internship.management.internshipmanagementbackend.dto.SupervisorTokenVerificationResponse;
import com.internship.management.internshipmanagementbackend.model.Academic_Semester;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.model.Token_Auth;
import com.internship.management.internshipmanagementbackend.repository.TokenAuthRepository;
import com.internship.management.internshipmanagementbackend.security.AuthException;

@ExtendWith(MockitoExtension.class)
class SupervisorTokenServiceTest {

	@Mock
	private TokenAuthRepository tokenAuthRepository;

	private SupervisorTokenService supervisorTokenService;

	@BeforeEach
	void setUp() {
		supervisorTokenService = new SupervisorTokenService(
			tokenAuthRepository,
			168,
			10,
			30,
			"http://localhost:4200"
		);
	}

	@Test
	void issueTokenStoresHashAndNotRawToken() {
		Internship_Application application = application();
		ArgumentCaptor<Token_Auth> captor = ArgumentCaptor.forClass(Token_Auth.class);
		when(tokenAuthRepository.findByApplicationApplicationId(11L)).thenReturn(Optional.empty());
		when(tokenAuthRepository.save(any(Token_Auth.class))).thenAnswer(invocation -> invocation.getArgument(0));

		SupervisorTokenService.IssuedSupervisorToken issued = supervisorTokenService.issueToken(application);

		verify(tokenAuthRepository).save(captor.capture());
		Token_Auth saved = captor.getValue();
		assertThat(saved.getTokenHash()).isNotEqualTo(issued.rawToken());
		assertThat(saved.getTokenHash()).doesNotContain(issued.rawToken());
		assertThat(saved.isUsed()).isFalse();
		assertThat(saved.getOtpCode()).matches("\\d{6}");
		assertThat(saved.getOtpExpiresAt()).isNotNull();
		assertThat(saved.getIssuedAt()).isNotNull();
		assertThat(saved.getExpiresAt()).isAfter(saved.getIssuedAt());
		assertThat(issued.supervisorLink()).contains("/supervisor/verify-token?token=");
		assertThat(issued.verificationCode()).isEqualTo(saved.getOtpCode());
	}

	@Test
	void verifyTokenReturnsApplicationSummaryForValidRawToken() {
		Internship_Application application = application();
		ArgumentCaptor<Token_Auth> captor = ArgumentCaptor.forClass(Token_Auth.class);
		when(tokenAuthRepository.findByApplicationApplicationId(11L)).thenReturn(Optional.empty());
		when(tokenAuthRepository.save(any(Token_Auth.class))).thenAnswer(invocation -> invocation.getArgument(0));

		SupervisorTokenService.IssuedSupervisorToken issued = supervisorTokenService.issueToken(application);
		verify(tokenAuthRepository).save(captor.capture());
		Token_Auth saved = captor.getValue();
		when(tokenAuthRepository.findByTokenHash(saved.getTokenHash())).thenReturn(Optional.of(saved));

		SupervisorTokenVerificationResponse response = supervisorTokenService.verifyToken(issued.rawToken());

		assertThat(response.application_id()).isEqualTo(11L);
		assertThat(response.student_name()).isEqualTo("Jane Doe");
		assertThat(response.student_no()).isEqualTo("22000001");
		assertThat(response.student_department()).isEqualTo("Computer Engineering");
		assertThat(response.company_name()).isEqualTo("Example Company");
		assertThat(response.supervisor_email()).isEqualTo("mentor@example.com");
		assertThat(response.status()).isEqualTo("APPROVED");
	}

	@Test
	void verifyTokenRejectsMissingToken() {
		assertThatThrownBy(() -> supervisorTokenService.verifyToken(" "))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage("token is required.");

		verify(tokenAuthRepository, never()).findByTokenHash(any());
	}

	@Test
	void verifyTokenRejectsRandomToken() {
		when(tokenAuthRepository.findByTokenHash(any())).thenReturn(Optional.empty());

		assertThatThrownBy(() -> supervisorTokenService.verifyToken("random-token"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Supervisor token is invalid.");
	}

	@Test
	void verifyTokenRejectsExpiredAndUsedTokens() {
		Internship_Application application = application();
		Token_Auth expired = tokenAuth(application);
		expired.setExpiresAt(Instant.now().minusSeconds(5));
		when(tokenAuthRepository.findByTokenHash(any())).thenReturn(Optional.of(expired));

		assertThatThrownBy(() -> supervisorTokenService.verifyToken("expired-token"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Supervisor token is expired.");

		Token_Auth used = tokenAuth(application);
		used.setUsed(true);
		when(tokenAuthRepository.findByTokenHash(any())).thenReturn(Optional.of(used));

		assertThatThrownBy(() -> supervisorTokenService.verifyToken("used-token"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Supervisor token has already been used.");
	}

	@Test
	void requestCodeRegeneratesCodeAndExpiryForValidToken() {
		Internship_Application application = application();
		ArgumentCaptor<Token_Auth> captor = ArgumentCaptor.forClass(Token_Auth.class);
		when(tokenAuthRepository.findByApplicationApplicationId(11L)).thenReturn(Optional.empty());
		when(tokenAuthRepository.save(any(Token_Auth.class))).thenAnswer(invocation -> invocation.getArgument(0));

		SupervisorTokenService.IssuedSupervisorToken issued = supervisorTokenService.issueToken(application);
		verify(tokenAuthRepository).save(captor.capture());
		Token_Auth saved = captor.getValue();
		when(tokenAuthRepository.findByTokenHash(saved.getTokenHash())).thenReturn(Optional.of(saved));

		var response = supervisorTokenService.requestCode(issued.rawToken());

		assertThat(response.supervisor_email()).isEqualTo("mentor@example.com");
		assertThat(response.dev_verification_code()).matches("\\d{6}");
		assertThat(response.dev_verification_code()).isEqualTo(saved.getOtpCode());
		assertThat(response.code_expires_at()).isEqualTo(saved.getOtpExpiresAt());
		assertThat(saved.getVerifiedAt()).isNull();
	}

	@Test
	void requestCodeRejectsMissingInvalidExpiredAndUsedToken() {
		assertThatThrownBy(() -> supervisorTokenService.requestCode(" "))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage("token is required.");

		when(tokenAuthRepository.findByTokenHash(any())).thenReturn(Optional.empty());
		assertThatThrownBy(() -> supervisorTokenService.requestCode("random-token"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Supervisor token is invalid.");

		Token_Auth expired = tokenAuth(application());
		expired.setExpiresAt(Instant.now().minusSeconds(5));
		when(tokenAuthRepository.findByTokenHash(any())).thenReturn(Optional.of(expired));
		assertThatThrownBy(() -> supervisorTokenService.requestCode("expired-token"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Supervisor token is expired.");

		Token_Auth used = tokenAuth(application());
		used.setUsed(true);
		when(tokenAuthRepository.findByTokenHash(any())).thenReturn(Optional.of(used));
		assertThatThrownBy(() -> supervisorTokenService.requestCode("used-token"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Supervisor token has already been used.");
	}

	@Test
	void verifyCodeCreatesHashedSupervisorAccessToken() {
		Internship_Application application = application();
		ArgumentCaptor<Token_Auth> captor = ArgumentCaptor.forClass(Token_Auth.class);
		when(tokenAuthRepository.findByApplicationApplicationId(11L)).thenReturn(Optional.empty());
		when(tokenAuthRepository.save(any(Token_Auth.class))).thenAnswer(invocation -> invocation.getArgument(0));

		SupervisorTokenService.IssuedSupervisorToken issued = supervisorTokenService.issueToken(application);
		verify(tokenAuthRepository).save(captor.capture());
		Token_Auth saved = captor.getValue();
		when(tokenAuthRepository.findByTokenHash(saved.getTokenHash())).thenReturn(Optional.of(saved));
		var codeResponse = supervisorTokenService.requestCode(issued.rawToken());

		var response = supervisorTokenService.verifyCode(issued.rawToken(), codeResponse.dev_verification_code());

		assertThat(response.supervisor_access_token()).isNotBlank();
		assertThat(response.supervisor_access_token()).isNotEqualTo(saved.getSupervisorAccessTokenHash());
		assertThat(saved.getSupervisorAccessTokenHash()).doesNotContain(response.supervisor_access_token());
		assertThat(saved.getSupervisorAccessTokenExpiresAt()).isEqualTo(response.access_token_expires_at());
		assertThat(saved.getVerifiedAt()).isNotNull();
		assertThat(saved.isUsed()).isFalse();
		assertThat(response.internship().application_id()).isEqualTo(11L);
	}

	@Test
	void findVerifiedAccessReturnsApplicationForValidAccessToken() {
		Internship_Application application = application();
		ArgumentCaptor<Token_Auth> captor = ArgumentCaptor.forClass(Token_Auth.class);
		when(tokenAuthRepository.findByApplicationApplicationId(11L)).thenReturn(Optional.empty());
		when(tokenAuthRepository.save(any(Token_Auth.class))).thenAnswer(invocation -> invocation.getArgument(0));

		SupervisorTokenService.IssuedSupervisorToken issued = supervisorTokenService.issueToken(application);
		verify(tokenAuthRepository).save(captor.capture());
		Token_Auth saved = captor.getValue();
		when(tokenAuthRepository.findByTokenHash(saved.getTokenHash())).thenReturn(Optional.of(saved));
		var codeResponse = supervisorTokenService.requestCode(issued.rawToken());
		var verifiedResponse = supervisorTokenService.verifyCode(issued.rawToken(), codeResponse.dev_verification_code());
		when(tokenAuthRepository.findBySupervisorAccessTokenHash(saved.getSupervisorAccessTokenHash()))
			.thenReturn(Optional.of(saved));

		Internship_Application resolved = supervisorTokenService.findVerifiedAccess(verifiedResponse.supervisor_access_token());

		assertThat(resolved.getApplicationId()).isEqualTo(11L);
	}

	@Test
	void findVerifiedAccessRejectsMissingInvalidUnverifiedAndExpiredAccessToken() {
		assertThatThrownBy(() -> supervisorTokenService.findVerifiedAccess(" "))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage("supervisor_access_token is required.");

		when(tokenAuthRepository.findBySupervisorAccessTokenHash(any())).thenReturn(Optional.empty());
		assertThatThrownBy(() -> supervisorTokenService.findVerifiedAccess("random-token"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Supervisor access token is invalid.");

		Token_Auth unverified = tokenAuth(application());
		unverified.setSupervisorAccessTokenHash("hashed-access");
		unverified.setSupervisorAccessTokenExpiresAt(Instant.now().plusSeconds(600));
		when(tokenAuthRepository.findBySupervisorAccessTokenHash(any())).thenReturn(Optional.of(unverified));
		assertThatThrownBy(() -> supervisorTokenService.findVerifiedAccess("unverified-token"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Supervisor access is not verified.");

		Token_Auth expired = tokenAuth(application());
		expired.setVerifiedAt(Instant.now());
		expired.setSupervisorAccessTokenHash("hashed-access");
		expired.setSupervisorAccessTokenExpiresAt(Instant.now().minusSeconds(5));
		when(tokenAuthRepository.findBySupervisorAccessTokenHash(any())).thenReturn(Optional.of(expired));
		assertThatThrownBy(() -> supervisorTokenService.findVerifiedAccess("expired-token"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Supervisor access token is expired.");
	}

	@Test
	void verifyCodeRejectsMissingWrongAndExpiredCode() {
		Internship_Application application = application();
		Token_Auth tokenAuth = tokenAuth(application);
		when(tokenAuthRepository.findByTokenHash(any())).thenReturn(Optional.of(tokenAuth));

		assertThatThrownBy(() -> supervisorTokenService.verifyCode("valid-token", " "))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage("verification_code is required.");

		assertThatThrownBy(() -> supervisorTokenService.verifyCode("valid-token", "000000"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Verification code is invalid.");

		tokenAuth.setOtpExpiresAt(Instant.now().minusSeconds(5));
		assertThatThrownBy(() -> supervisorTokenService.verifyCode("valid-token", "123456"))
			.isInstanceOf(AuthException.class)
			.hasMessage("Verification code is expired.");
	}

	private Token_Auth tokenAuth(Internship_Application application) {
		Token_Auth tokenAuth = new Token_Auth();
		tokenAuth.setApplication(application);
		tokenAuth.setTokenHash("hashed");
		tokenAuth.setIssuedAt(Instant.now());
		tokenAuth.setExpiresAt(Instant.now().plusSeconds(3600));
		tokenAuth.setUsed(false);
		tokenAuth.setOtpCode("123456");
		tokenAuth.setOtpExpiresAt(Instant.now().plusSeconds(600));
		return tokenAuth;
	}

	private Internship_Application application() {
		Student student = new Student();
		student.setUserId(7L);
		student.setEmail("student@example.com");
		student.setPassword("secret");
		student.setFirstName("Jane");
		student.setLastName("Doe");
		student.setStudentNo("22000001");
		student.setDepartment("Computer Engineering");
		student.setYearOfEnrollment(2023);

		Academic_Semester semester = new Academic_Semester();
		semester.setSemesterId(3L);

		Internship_Application application = new Internship_Application();
		application.setApplicationId(11L);
		application.setStudent(student);
		application.setAcademicSemester(semester);
		application.setCompanyName("Example Company");
		application.setCompanyTaxId("1234567890");
		application.setSupervisorEmail("mentor@example.com");
		application.setStartDate(LocalDate.of(2026, 7, 1));
		application.setEndDate(LocalDate.of(2026, 8, 1));
		application.setStatus("APPROVED");
		return application;
	}
}
