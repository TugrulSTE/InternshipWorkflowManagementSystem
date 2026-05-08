package com.internship.management.internshipmanagementbackend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.internship.management.internshipmanagementbackend.dto.FaqRequest;
import com.internship.management.internshipmanagementbackend.dto.FaqResponse;
import com.internship.management.internshipmanagementbackend.service.FaqService;

@ExtendWith(MockitoExtension.class)
class FaqControllerTest {

	/*
	 * Unit tests for FaqController.
	 * The service is mocked, so these tests focus only on HTTP status codes
	 * and response bodies returned by the controller.
	 */
	@Mock
	private FaqService faqService;

	private FaqController controller;

	@BeforeEach
	void setUp() {
		controller = new FaqController(faqService);
	}

	@Test
	void listFaqs() {
		List<FaqResponse> expected = List.of(new FaqResponse(1L, "Question?", "A long answer."));
		when(faqService.listFaqs()).thenReturn(expected);

		ResponseEntity<?> response = controller.listFaqs();

		assertEquals(HttpStatus.OK, response.getStatusCode());
		assertEquals(expected, response.getBody());
	}

	@Test
	void listFaqsReturnsMultipleFaqs() {
		List<FaqResponse> expected = List.of(
			new FaqResponse(1L, "First question?", "First answer."),
			new FaqResponse(2L, "Second question?", "Second answer."),
			new FaqResponse(3L, "Third question?", "Third answer.")
		);
		when(faqService.listFaqs()).thenReturn(expected);

		ResponseEntity<?> response = controller.listFaqs();

		assertEquals(HttpStatus.OK, response.getStatusCode());
		List<?> body = assertInstanceOf(List.class, response.getBody());
		assertEquals(3, body.size());
	}

	@Test
	void listFaqsReturnsEmptyList() {
		List<FaqResponse> expected = List.of();
		when(faqService.listFaqs()).thenReturn(expected);

		ResponseEntity<?> response = controller.listFaqs();

		assertEquals(HttpStatus.OK, response.getStatusCode());
		List<?> body = assertInstanceOf(List.class, response.getBody());
		assertEquals(0, body.size());
	}

	@Test
	void createFaq() {
		FaqRequest request = new FaqRequest("Question?", "A long answer.");
		FaqResponse expected = new FaqResponse(2L, "Question?", "A long answer.");
		when(faqService.createFaq(request)).thenReturn(expected);

		ResponseEntity<?> response = controller.createFaq(request);

		assertEquals(HttpStatus.CREATED, response.getStatusCode());
		assertEquals(expected, response.getBody());
	}

	@Test
	void createFaqReturnsBadRequestWhenInvalid() {
		FaqRequest request = new FaqRequest("", "A long answer.");
		when(faqService.createFaq(request)).thenThrow(new IllegalArgumentException("question is required."));

		ResponseEntity<?> response = controller.createFaq(request);

		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
		Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
		assertEquals("question is required.", body.get("message"));
	}

	@Test
	void updateFaqReturnsNotFoundWhenMissing() {
		FaqRequest request = new FaqRequest("Question?", "A long answer.");
		when(faqService.updateFaq(404L, request)).thenThrow(new NoSuchElementException("FAQ not found."));

		ResponseEntity<?> response = controller.updateFaq(404L, request);

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
		Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
		assertEquals("FAQ not found.", body.get("message"));
	}

	@Test
	void deleteFaq() {
		doNothing().when(faqService).deleteFaq(7L);

		ResponseEntity<?> response = controller.deleteFaq(7L);

		assertEquals(HttpStatus.OK, response.getStatusCode());
		Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
		assertEquals("FAQ deleted successfully.", body.get("message"));
		verify(faqService, times(1)).deleteFaq(7L);
	}

	@Test
	void deleteFaqReturnsNotFoundWhenMissing() {
		doThrow(new NoSuchElementException("FAQ not found.")).when(faqService).deleteFaq(404L);

		ResponseEntity<?> response = controller.deleteFaq(404L);

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
		Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
		assertEquals("FAQ not found.", body.get("message"));
	}
}
