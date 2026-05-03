package com.internship.management.internshipmanagementbackend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.internship.management.internshipmanagementbackend.dto.SystemRuleRequest;
import com.internship.management.internshipmanagementbackend.dto.SystemRuleResponse;
import com.internship.management.internshipmanagementbackend.service.SystemRuleService;

@ExtendWith(MockitoExtension.class)
class SystemRuleControllerTest {

    @Mock
    private SystemRuleService systemRuleService;

    private SystemRuleController controller;

    @BeforeEach
    void setUp() {
        controller = new SystemRuleController(systemRuleService);
    }

    @Test
    void getRulesReturnsCurrentRules() {
        SystemRuleResponse expected = new SystemRuleResponse(20, false, false, 80.0);
        when(systemRuleService.getRules()).thenReturn(expected);

        ResponseEntity<SystemRuleResponse> response = controller.getRules();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(systemRuleService, times(1)).getRules();
    }

    @Test
    void updateRulesReturnsUpdatedRules() {
        SystemRuleRequest request = new SystemRuleRequest();
        request.setMinDays(25);
        request.setAllowSameCompany(true);
        request.setAllowFirstYearInternship(true);
        request.setMinAttendancePercentage(90.0);
        SystemRuleResponse expected = new SystemRuleResponse(25, true, true, 90.0);
        when(systemRuleService.updateRules(request)).thenReturn(expected);

        ResponseEntity<SystemRuleResponse> response = controller.updateRules(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(systemRuleService, times(1)).updateRules(request);
    }
}

