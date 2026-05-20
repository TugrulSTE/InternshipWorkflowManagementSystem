package com.internship.management.internshipmanagementbackend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;

import com.internship.management.internshipmanagementbackend.dto.auth.CurrentUserResponse;
import com.internship.management.internshipmanagementbackend.dto.auth.LoginRequest;
import com.internship.management.internshipmanagementbackend.dto.auth.LoginResponse;
import com.internship.management.internshipmanagementbackend.model.UserRole;
import com.internship.management.internshipmanagementbackend.security.AuthException;
import com.internship.management.internshipmanagementbackend.security.AuthenticatedUser;
import com.internship.management.internshipmanagementbackend.service.AuthService;
import com.internship.management.internshipmanagementbackend.service.RefreshTokenService;

import jakarta.servlet.http.Cookie;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private Authentication authentication;

    private AuthController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthController(authService, refreshTokenService, false);
    }

    @Test
    void loginReturnsSessionAndRefreshCookie() {
        LoginRequest request = new LoginRequest("student@cs.hacettepe.edu.tr", "secret", "STUDENT", true);
        LoginResponse loginResponse = new LoginResponse("access-token", Instant.parse("2030-01-01T00:00:00Z"), currentUser());
        when(authService.login(request)).thenReturn(new AuthService.AuthSession(loginResponse, "refresh-123", true));

        ResponseEntity<?> response = controller.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(loginResponse, response.getBody());
        assertTrue(headerValue(response).contains("refresh_token=refresh-123"));
        verify(authService, times(1)).login(request);
    }

    @Test
    void loginReturnsServiceErrorStatus() {
        LoginRequest request = new LoginRequest("student@cs.hacettepe.edu.tr", "secret", "STUDENT", false);
        when(authService.login(request)).thenThrow(new AuthException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));

        ResponseEntity<?> response = controller.login(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid email or password.", ((Map<?, ?>) response.getBody()).get("message"));
    }

    @Test
    void meReturnsUnauthorizedWhenAuthenticationMissing() {
        ResponseEntity<?> response = controller.me(null);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Authentication is required.", ((Map<?, ?>) response.getBody()).get("message"));
    }

    @Test
    void meReturnsCurrentUserWhenAuthenticated() {
        AuthenticatedUser principal = new AuthenticatedUser(1L, "student@cs.hacettepe.edu.tr", UserRole.STUDENT);
        when(authentication.getPrincipal()).thenReturn(principal);
        CurrentUserResponse userResponse = currentUser();
        when(authService.currentUser(principal)).thenReturn(userResponse);

        ResponseEntity<?> response = controller.me(authentication);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(userResponse, response.getBody());
    }

    @Test
    void refreshReturnsNewSessionAndCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("refresh_token", "old-refresh"));
        LoginResponse loginResponse = new LoginResponse("new-access", Instant.parse("2030-01-01T00:00:00Z"), currentUser());
        when(authService.refresh("old-refresh")).thenReturn(new AuthService.AuthSession(loginResponse, "new-refresh", false));

        ResponseEntity<?> response = controller.refresh(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(loginResponse, response.getBody());
        assertTrue(headerValue(response).contains("refresh_token=new-refresh"));
    }

    @Test
    void refreshClearsCookieWhenServiceThrows() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("refresh_token", "old-refresh"));
        when(authService.refresh("old-refresh")).thenThrow(new AuthException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid."));

        ResponseEntity<?> response = controller.refresh(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Refresh token is invalid.", ((Map<?, ?>) response.getBody()).get("message"));
        assertTrue(headerValue(response).contains("refresh_token="));
    }

    @Test
    void logoutRevokesRefreshTokenAndClearsCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("refresh_token", "refresh-abc"));

        ResponseEntity<?> response = controller.logout(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Logged out successfully.", ((Map<?, ?>) response.getBody()).get("message"));
        assertTrue(headerValue(response).contains("refresh_token="));
        verify(refreshTokenService, times(1)).revokeIfPresent("refresh-abc");
    }

    private CurrentUserResponse currentUser() {
        return new CurrentUserResponse(1L, "student@cs.hacettepe.edu.tr", "Test", "User", "22000001", UserRole.STUDENT, true);
    }

    private String headerValue(ResponseEntity<?> response) {
        return response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
    }
}
