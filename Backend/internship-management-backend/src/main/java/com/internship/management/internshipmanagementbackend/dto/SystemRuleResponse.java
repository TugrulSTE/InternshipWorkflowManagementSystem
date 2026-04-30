package com.internship.management.internshipmanagementbackend.dto;

public class SystemRuleResponse {
    private Integer minDays;
    private Boolean allowSameCompany;

    private Boolean allowFirstYearInternship;
    private Double minAttendancePercentage;

    public SystemRuleResponse(Integer minDays, Boolean allowSameCompany, Boolean allowFirstYearInternship, Double minAttendancePercentage) {
        this.minDays = minDays;
        this.allowSameCompany = allowSameCompany;
        this.allowFirstYearInternship = allowFirstYearInternship;
        this.minAttendancePercentage = minAttendancePercentage;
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

    public Boolean getAllowFirstYearInternship() {
        return allowFirstYearInternship;
    }

    public void setAllowFirstYearInternship(Boolean allowFirstYearInternship) {
        this.allowFirstYearInternship = allowFirstYearInternship;
    }

    public Double getMinAttendancePercentage() {
        return minAttendancePercentage;
    }

    public void setMinAttendancePercentage(Double minAttendancePercentage) {
        this.minAttendancePercentage = minAttendancePercentage;
    }
}
