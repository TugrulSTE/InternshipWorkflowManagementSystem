package com.internship.management.internshipmanagementbackend.dto;

public class SystemRuleResponse {
    private Integer minDays;
    private Boolean allowSameCompany;

    public SystemRuleResponse(Integer minDays, Boolean allowSameCompany) {
        this.minDays = minDays;
        this.allowSameCompany = allowSameCompany;
    }

    public Integer getMinDays() {
        return minDays;
    }

    public void setMinDays(Integer minDays) {
        this.minDays = minDays;
    }

    public Boolean getAllowSameCompany() {
        return allowSameCompany;
    }

    public void setAllowSameCompany(Boolean allowSameCompany) {
        this.allowSameCompany = allowSameCompany;
    }
}
