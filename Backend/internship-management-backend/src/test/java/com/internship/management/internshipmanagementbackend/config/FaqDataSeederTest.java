package com.internship.management.internshipmanagementbackend.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.internship.management.internshipmanagementbackend.model.Faq;
import com.internship.management.internshipmanagementbackend.repository.FaqRepository;

@ExtendWith(MockitoExtension.class)
class FaqDataSeederTest {

	/*
	 * Unit tests for startup FAQ seed data.
	 * They make sure default questions are inserted into an empty table,
	 * but not inserted again when FAQ records already exist.
	 */
	@Mock
	private FaqRepository faqRepository;

	@Test
	void seedsDefaultFaqsWhenTableIsEmpty() {
		when(faqRepository.count()).thenReturn(0L);

		new FaqDataSeeder(faqRepository).run();

		ArgumentCaptor<List<Faq>> faqsCaptor = ArgumentCaptor.forClass(List.class);
		verify(faqRepository).saveAll(faqsCaptor.capture());
		List<Faq> faqs = faqsCaptor.getValue();
		assertEquals(4, faqs.size());
		assertEquals("Staj raporumu ne zamana kadar teslim etmeliyim?", faqs.get(0).getQuestion());
	}

	@Test
	void doesNotSeedWhenFaqsAlreadyExist() {
		when(faqRepository.count()).thenReturn(1L);

		new FaqDataSeeder(faqRepository).run();

		verify(faqRepository, never()).saveAll(anyList());
	}
}
