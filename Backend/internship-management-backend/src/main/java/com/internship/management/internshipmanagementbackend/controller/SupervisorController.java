package com.internship.management.internshipmanagementbackend.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.dto.SupervisorCodeRequest;
import com.internship.management.internshipmanagementbackend.dto.SupervisorCodeVerificationRequest;
import com.internship.management.internshipmanagementbackend.security.AuthException;
import com.internship.management.internshipmanagementbackend.service.SupervisorTokenService;

@RestController
@RequestMapping("/api/supervisor")
@CrossOrigin(origins = "http://localhost:4200")
public class SupervisorController {

	private final SupervisorTokenService supervisorTokenService;

	public SupervisorController(SupervisorTokenService supervisorTokenService) {
		this.supervisorTokenService = supervisorTokenService;
	}

	@GetMapping("/verify-token")
	public ResponseEntity<?> verifyToken(@RequestParam(value = "token", required = false) String token) {
		try {
			return ResponseEntity.ok(supervisorTokenService.verifyToken(token));
		} catch (IllegalArgumentException exception) {
			return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
		} catch (AuthException exception) {
			return ResponseEntity.status(exception.getStatus()).body(Map.of("message", exception.getMessage()));
		}
	}

	@PostMapping("/request-code")
	public ResponseEntity<?> requestCode(@RequestBody SupervisorCodeRequest request) {
		try {
			return ResponseEntity.ok(supervisorTokenService.requestCode(request == null ? null : request.token()));
		} catch (IllegalArgumentException exception) {
			return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
		} catch (AuthException exception) {
			return ResponseEntity.status(exception.getStatus()).body(Map.of("message", exception.getMessage()));
		}
	}

	@PostMapping("/verify-code")
	public ResponseEntity<?> verifyCode(@RequestBody SupervisorCodeVerificationRequest request) {
		try {
			return ResponseEntity.ok(supervisorTokenService.verifyCode(
				request == null ? null : request.token(),
				request == null ? null : request.verification_code()
			));
		} catch (IllegalArgumentException exception) {
			return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
		} catch (AuthException exception) {
			return ResponseEntity.status(exception.getStatus()).body(Map.of("message", exception.getMessage()));
		}
	}
}
