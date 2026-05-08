package com.internship.management.internshipmanagementbackend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.dto.SystemRuleRequest;
import com.internship.management.internshipmanagementbackend.dto.SystemRuleResponse;
import com.internship.management.internshipmanagementbackend.service.SystemRuleService;

@RestController
@RequestMapping("/api/rules")
@CrossOrigin(origins = "http://localhost:4200")
public class SystemRuleController {

    private final SystemRuleService systemRuleService;

    public SystemRuleController(SystemRuleService systemRuleService) {
        this.systemRuleService = systemRuleService;
    }

    @GetMapping
    public ResponseEntity<SystemRuleResponse> getRules() {
        return ResponseEntity.ok(systemRuleService.getRules());
    }

    @PutMapping
    public ResponseEntity<SystemRuleResponse> updateRules(@RequestBody SystemRuleRequest request) {
        return ResponseEntity.ok(systemRuleService.updateRules(request));
    }
}
