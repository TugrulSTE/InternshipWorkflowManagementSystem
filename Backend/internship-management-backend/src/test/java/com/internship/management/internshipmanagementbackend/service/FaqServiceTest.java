package com.internship.management.internshipmanagementbackend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import com.internship.management.internshipmanagementbackend.dto.FaqRequest;
import com.internship.management.internshipmanagementbackend.dto.FaqResponse;
import com.internship.management.internshipmanagementbackend.model.Faq;
import com.internship.management.internshipmanagementbackend.repository.FaqRepository;

@ExtendWith(MockitoExtension.class)
class FaqServiceTest {

	/*
	 * Unit tests for FaqService.
	 * They verify validation, sorting, update/delete lookup behavior,
	 * and that repository methods are called correctly.
	 */
	@Mock
	private FaqRepository faqRepository;

	@InjectMocks
	private FaqService faqService;

	@Test
	void listFaqsReturnsFaqsSortedById() {
		when(faqRepository.findAll(any(Sort.class))).thenReturn(List.of(faq(1L, "Question?", "Long answer.")));

		List<FaqResponse> responses = faqService.listFaqs();

		assertEquals(1, responses.size());
		assertEquals(1L, responses.get(0).id());
		assertEquals("Question?", responses.get(0).question());

		ArgumentCaptor<Sort> sortCaptor = ArgumentCaptor.forClass(Sort.class);
		verify(faqRepository).findAll(sortCaptor.capture());
		assertEquals(Sort.by(Sort.Direction.ASC, "id"), sortCaptor.getValue());
	}

	@Test
	void listFaqsReturnsMultipleFaqsSortedById() {
		List<Faq> faqs = List.of(
			faq(1L, "First question?", "First answer here."),
			faq(2L, "Second question?", "Second answer here."),
			faq(3L, "Third question?", "Third answer here.")
		);
		when(faqRepository.findAll(any(Sort.class))).thenReturn(faqs);

		List<FaqResponse> responses = faqService.listFaqs();

		assertEquals(3, responses.size());
		assertEquals(1L, responses.get(0).id());
		assertEquals(2L, responses.get(1).id());
		assertEquals(3L, responses.get(2).id());
		assertEquals("First question?", responses.get(0).question());
		assertEquals("Second answer here.", responses.get(1).answer());
	}

	@Test
	void listFaqsReturnsEmptyListWhenNoFaqsExist() {
		when(faqRepository.findAll(any(Sort.class))).thenReturn(List.of());

		List<FaqResponse> responses = faqService.listFaqs();

		assertEquals(0, responses.size());
		verify(faqRepository, times(1)).findAll(any(Sort.class));
	}

	@Test
	void listFaqsCallsRepositoryWithAscendingSortById() {
		when(faqRepository.findAll(any(Sort.class))).thenReturn(List.of());

		faqService.listFaqs();

		ArgumentCaptor<Sort> sortCaptor = ArgumentCaptor.forClass(Sort.class);
		verify(faqRepository).findAll(sortCaptor.capture());
		Sort sort = sortCaptor.getValue();
		assertEquals(Sort.by(Sort.Direction.ASC, "id"), sort);
	}

	@Test
	void createFaqTrimsAndSavesFaq() {
		FaqRequest request = new FaqRequest(" Question? ", " A long answer. ");
		when(faqRepository.save(any(Faq.class))).thenAnswer(invocation -> {
			Faq saved = invocation.getArgument(0);
			saved.setId(5L);
			return saved;
		});

		FaqResponse response = faqService.createFaq(request);

		assertEquals(5L, response.id());
		assertEquals("Question?", response.question());
		assertEquals("A long answer.", response.answer());
	}

	@Test
	void createFaqRejectsMissingQuestion() {
		IllegalArgumentException exception = assertThrows(
			IllegalArgumentException.class,
			() -> faqService.createFaq(new FaqRequest(" ", "A long answer."))
		);

		assertEquals("question is required.", exception.getMessage());
		verify(faqRepository, never()).save(any());
	}

	@Test
	void createFaqRejectsTooShortAnswer() {
		IllegalArgumentException exception = assertThrows(
			IllegalArgumentException.class,
			() -> faqService.createFaq(new FaqRequest("Question?", "short"))
		);

		assertEquals("answer must be at least 10 characters.", exception.getMessage());
		verify(faqRepository, never()).save(any());
	}

	@Test
	void updateFaqReturnsNotFoundWhenFaqDoesNotExist() {
		when(faqRepository.findById(404L)).thenReturn(Optional.empty());

		NoSuchElementException exception = assertThrows(
			NoSuchElementException.class,
			() -> faqService.updateFaq(404L, new FaqRequest("Question?", "A long answer."))
		);

		assertEquals("FAQ not found.", exception.getMessage());
		verify(faqRepository, never()).save(any());
	}

	@Test
	void deleteFaqDeletesExistingFaq() {
		Faq faq = faq(9L, "Question?", "Long answer.");
		when(faqRepository.findById(9L)).thenReturn(Optional.of(faq));

		faqService.deleteFaq(9L);

		verify(faqRepository, times(1)).delete(faq);
	}

	private Faq faq(Long id, String question, String answer) {
		Faq faq = new Faq();
		faq.setId(id);
		faq.setQuestion(question);
		faq.setAnswer(answer);
		return faq;
	}
}
