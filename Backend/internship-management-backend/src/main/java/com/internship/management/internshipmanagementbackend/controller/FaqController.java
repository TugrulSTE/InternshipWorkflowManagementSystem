package com.internship.management.internshipmanagementbackend.controller;

import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.dto.FaqRequest;
import com.internship.management.internshipmanagementbackend.dto.FaqResponse;
import com.internship.management.internshipmanagementbackend.service.FaqService;

@RestController
@RequestMapping("/api/faqs")
@CrossOrigin(origins = "http://localhost:4200")
public class FaqController {

	/*
	 * REST controller for the Angular FAQ page.
	 * It receives HTTP requests, calls FaqService, and converts common errors
	 * into readable HTTP responses such as 400 Bad Request or 404 Not Found.
	 */
	private final FaqService faqService;

	public FaqController(FaqService faqService) {
		this.faqService = faqService;
	}

	@GetMapping
	public ResponseEntity<?> listFaqs() {
		// Any logged-in user can view FAQs; security is configured in SecurityConfig.
		return ResponseEntity.ok(faqService.listFaqs());
	}

	@PostMapping
	public ResponseEntity<?> createFaq(@RequestBody FaqRequest request) {
		try {
			// Admin sends question/answer JSON, service validates and saves it.
			FaqResponse response = faqService.createFaq(request);
			return ResponseEntity.status(HttpStatus.CREATED).body(response);
		} catch (IllegalArgumentException exception) {
			return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
		}
	}

	@PutMapping("/{id}")
	public ResponseEntity<?> updateFaq(@PathVariable Long id, @RequestBody FaqRequest request) {
		try {
			// Update the existing FAQ with the id from the URL.
			return ResponseEntity.ok(faqService.updateFaq(id, request));
		} catch (IllegalArgumentException exception) {
			return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
		} catch (NoSuchElementException exception) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
		}
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<?> deleteFaq(@PathVariable Long id) {
		try {
			// Delete only after the service confirms that the FAQ exists.
			faqService.deleteFaq(id);
			return ResponseEntity.ok(Map.of("message", "FAQ deleted successfully."));
		} catch (IllegalArgumentException exception) {
			return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
		} catch (NoSuchElementException exception) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
		}
	}
}
