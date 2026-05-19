package com.internship.management.internshipmanagementbackend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.internship.management.internshipmanagementbackend.dto.SystemRuleRequest;
import com.internship.management.internshipmanagementbackend.dto.SystemRuleResponse;
import com.internship.management.internshipmanagementbackend.model.SystemRule;
import com.internship.management.internshipmanagementbackend.repository.SystemRuleRepository;

@ExtendWith(MockitoExtension.class)
class SystemRuleServiceTest {

	@Mock
	private SystemRuleRepository systemRuleRepository;

	@InjectMocks
	private SystemRuleService systemRuleService;

	private SystemRule defaultRule;

	@BeforeEach
	void setUp() {
		defaultRule = new SystemRule();
		defaultRule.setId(1L);
		defaultRule.setMinDays(20);
		defaultRule.setAllowSameCompany(false);
		defaultRule.setAllowFirstYearInternship(false);
		defaultRule.setMinAttendancePercentage(80.0);
	}

	@Test
	void getActiveRuleEntityReturnsExistingRule() {
		when(systemRuleRepository.findById(1L)).thenReturn(Optional.of(defaultRule));

		SystemRule result = systemRuleService.getActiveRuleEntity();

		assertNotNull(result);
		assertEquals(20, result.getMinDays());
		assertEquals(80.0, result.getMinAttendancePercentage());
	}

	@Test
	void getActiveRuleEntityCreatesDefaultRuleIfNotFound() {
		when(systemRuleRepository.findById(1L)).thenReturn(Optional.empty());
		when(systemRuleRepository.save(any(SystemRule.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		SystemRule result = systemRuleService.getActiveRuleEntity();

		assertNotNull(result);
		assertEquals(1L, result.getId());
		assertEquals(20, result.getMinDays());
		assertFalse(result.getAllowSameCompany());
		verify(systemRuleRepository).save(any(SystemRule.class));
	}

	@Test
	void getRulesReturnsResponseFromEntity() {
		when(systemRuleRepository.findById(1L)).thenReturn(Optional.of(defaultRule));

		SystemRuleResponse result = systemRuleService.getRules();

		assertNotNull(result);
		assertEquals(20, result.getMinDays());
		assertEquals(80.0, result.getMinAttendancePercentage());
		assertFalse(result.getAllowSameCompany());
		assertFalse(result.getAllowFirstYearInternship());
	}

	@Test
	void updateRulesSuccessfully() {
		SystemRuleRequest request = new SystemRuleRequest();
		request.setMinDays(25);
		request.setAllowSameCompany(true);

		when(systemRuleRepository.findById(1L)).thenReturn(Optional.of(defaultRule));
		when(systemRuleRepository.save(any(SystemRule.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		SystemRuleResponse result = systemRuleService.updateRules(request);

		assertNotNull(result);
		assertEquals(25, result.getMinDays());
		assertTrue(result.getAllowSameCompany());

		ArgumentCaptor<SystemRule> saveCaptor = ArgumentCaptor.forClass(SystemRule.class);
		verify(systemRuleRepository).save(saveCaptor.capture());
		SystemRule saved = saveCaptor.getValue();
		assertEquals(25, saved.getMinDays());
		assertTrue(saved.getAllowSameCompany());
	}

	@Test
	void updateRulesWithNullFieldsDoesNotChange() {
		SystemRuleRequest request = new SystemRuleRequest();
		request.setMinDays(null);
		request.setAllowSameCompany(null);

		when(systemRuleRepository.findById(1L)).thenReturn(Optional.of(defaultRule));
		when(systemRuleRepository.save(any(SystemRule.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		SystemRuleResponse result = systemRuleService.updateRules(request);

		assertEquals(20, result.getMinDays());
		assertFalse(result.getAllowSameCompany());
	}

	@Test
	void updateRulesChangesMinAttendancePercentage() {
		SystemRuleRequest request = new SystemRuleRequest();
		request.setMinAttendancePercentage(85.5);

		when(systemRuleRepository.findById(1L)).thenReturn(Optional.of(defaultRule));
		when(systemRuleRepository.save(any(SystemRule.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		SystemRuleResponse result = systemRuleService.updateRules(request);

		assertEquals(85.5, result.getMinAttendancePercentage());
	}

	@Test
	void updateRulesChangesAllowFirstYearInternship() {
		SystemRuleRequest request = new SystemRuleRequest();
		request.setAllowFirstYearInternship(true);

		when(systemRuleRepository.findById(1L)).thenReturn(Optional.of(defaultRule));
		when(systemRuleRepository.save(any(SystemRule.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		SystemRuleResponse result = systemRuleService.updateRules(request);

		assertTrue(result.getAllowFirstYearInternship());
	}
}






