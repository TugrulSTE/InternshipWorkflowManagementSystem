package com.internship.management.internshipmanagementbackend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.internship.management.internshipmanagementbackend.model.RefreshToken;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.RefreshTokenRepository;
import com.internship.management.internshipmanagementbackend.security.AuthException;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

	@Mock
	private RefreshTokenRepository refreshTokenRepository;

	private RefreshTokenService refreshTokenService;

	private Student testUser;

	@BeforeEach
	void setUp() {
		testUser = new Student();
		testUser.setUserId(1L);
		testUser.setEmail("student@cs.hacettepe.edu.tr");

		// RefreshTokenService has a constructor with parameters, so we need to create it manually
		refreshTokenService = new RefreshTokenService(refreshTokenRepository, 8, 30);
	}

	@Test
	void createRefreshTokenSuccessfully() {
		when(refreshTokenRepository.save(any(RefreshToken.class)))
			.thenAnswer(invocation -> {
				RefreshToken token = invocation.getArgument(0);
				if (token.getRefreshTokenId() == null) token.setRefreshTokenId(1L);
				return token;
			});

		RefreshTokenService.IssuedRefreshToken result = refreshTokenService.create(testUser, false);

		assertNotNull(result);
		assertNotNull(result.rawToken());
		assertFalse(result.rememberMe());
		verify(refreshTokenRepository).save(any(RefreshToken.class));
	}

	@Test
	void createRefreshTokenWithRememberMe() {
		when(refreshTokenRepository.save(any(RefreshToken.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		RefreshTokenService.IssuedRefreshToken result = refreshTokenService.create(testUser, true);

		assertNotNull(result);
		assertTrue(result.rememberMe());
	}

	@Test
	void revokeIfPresentDoesNothingForNullToken() {
		refreshTokenService.revokeIfPresent(null);
		verify(refreshTokenRepository, never()).findByTokenHash(any());
	}

	@Test
	void revokeIfPresentDoesNothingForBlankToken() {
		refreshTokenService.revokeIfPresent("   ");
		verify(refreshTokenRepository, never()).findByTokenHash(any());
	}

	@Test
	void rememberRefreshDurationReturnsDuration() {
		Duration duration = refreshTokenService.rememberRefreshDuration();

		assertNotNull(duration);
		assertTrue(duration.toDays() > 0);
	}
}



