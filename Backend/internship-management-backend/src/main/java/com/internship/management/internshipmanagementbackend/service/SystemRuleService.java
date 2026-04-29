package com.internship.management.internshipmanagementbackend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.internship.management.internshipmanagementbackend.dto.SystemRuleRequest;
import com.internship.management.internshipmanagementbackend.dto.SystemRuleResponse;
import com.internship.management.internshipmanagementbackend.model.SystemRule;
import com.internship.management.internshipmanagementbackend.repository.SystemRuleRepository;

@Service
@Transactional
public class SystemRuleService {

    private final SystemRuleRepository systemRuleRepository;

    public SystemRuleService(SystemRuleRepository systemRuleRepository) {
        this.systemRuleRepository = systemRuleRepository;
    }

    public SystemRule getActiveRuleEntity() {
        return systemRuleRepository.findById(1L).orElseGet(() -> {
            SystemRule defaultRule = new SystemRule();
            defaultRule.setId(1L);
            defaultRule.setMinDays(20);
            defaultRule.setAllowSameCompany(false);
            return systemRuleRepository.save(defaultRule);
        });
    }

    public SystemRuleResponse getRules() {
        SystemRule rule = getActiveRuleEntity();
        return new SystemRuleResponse(rule.getMinDays(), rule.getAllowSameCompany());
    }

    public SystemRuleResponse updateRules(SystemRuleRequest request) {
        SystemRule rule = getActiveRuleEntity();
        
        if (request.getMinDays() != null) {
            rule.setMinDays(request.getMinDays());
        }
        if (request.getAllowSameCompany() != null) {
            rule.setAllowSameCompany(request.getAllowSameCompany());
        }

        SystemRule savedRule = systemRuleRepository.save(rule);
        return new SystemRuleResponse(savedRule.getMinDays(), savedRule.getAllowSameCompany());
    }
}
