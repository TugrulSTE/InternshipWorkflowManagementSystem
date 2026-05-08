package com.internship.management.internshipmanagementbackend.service;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.internship.management.internshipmanagementbackend.dto.FaqRequest;
import com.internship.management.internshipmanagementbackend.dto.FaqResponse;
import com.internship.management.internshipmanagementbackend.model.Faq;
import com.internship.management.internshipmanagementbackend.repository.FaqRepository;

@Service
public class FaqService {

	/*
	 * Business layer for FAQ management.
	 * The controller handles HTTP, this service handles validation,
	 * database lookup, saving, deleting, and DTO conversion.
	 */
	private final FaqRepository faqRepository;

	public FaqService(FaqRepository faqRepository) {
		this.faqRepository = faqRepository;
	}

	@Transactional(readOnly = true)
	public List<FaqResponse> listFaqs() {
		// Return FAQs in stable order so the frontend list is predictable.
		return faqRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
			.map(this::toResponse)
			.toList();
	}

	@Transactional
	public FaqResponse createFaq(FaqRequest request) {
		// Create a new entity, copy validated request data, then insert it.
		Faq faq = new Faq();
		applyRequest(faq, request);
		return toResponse(faqRepository.save(faq));
	}

	@Transactional
	public FaqResponse updateFaq(Long id, FaqRequest request) {
		// Load the existing FAQ first so missing ids become 404 in the controller.
		Faq faq = findFaq(id);
		applyRequest(faq, request);
		return toResponse(faqRepository.save(faq));
	}

	@Transactional
	public void deleteFaq(Long id) {
		// Reuse findFaq so deleting a non-existing id returns a clear error.
		Faq faq = findFaq(id);
		faqRepository.delete(faq);
	}

	private Faq findFaq(Long id) {
		// Central place for "FAQ must exist" checks used by update and delete.
		if (id == null) {
			throw new IllegalArgumentException("faq id is required.");
		}
		return faqRepository.findById(id)
			.orElseThrow(() -> new NoSuchElementException("FAQ not found."));
	}

	private void applyRequest(Faq faq, FaqRequest request) {
		// Copy only allowed frontend fields into the entity.
		if (request == null) {
			throw new IllegalArgumentException("FAQ payload is required.");
		}
		faq.setQuestion(validateText("question", request.question(), 5));
		faq.setAnswer(validateText("answer", request.answer(), 10));
	}

	private String validateText(String fieldName, String value, int minLength) {
		// Trim whitespace and reject empty or too-short values before saving.
		if (!StringUtils.hasText(value)) {
			throw new IllegalArgumentException(fieldName + " is required.");
		}
		String normalized = value.trim();
		if (normalized.length() < minLength) {
			throw new IllegalArgumentException(fieldName + " must be at least " + minLength + " characters.");
		}
		return normalized;
	}

	private FaqResponse toResponse(Faq faq) {
		// Convert entity to the public API shape used by Angular.
		return new FaqResponse(
			faq.getId(),
			faq.getQuestion(),
			faq.getAnswer()
		);
	}
}
