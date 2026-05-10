package com.internship.management.internshipmanagementbackend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "system_rules")
public class SystemRule {

    @Id
    private Long id = 1L; // Singleton entity

    @Column(name = "min_days", nullable = false)
    private Integer minDays = 20;

    @Column(name = "allow_same_company", nullable = false)
    private Boolean allowSameCompany = false;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    @Column(name = "allow_first_year_internship", nullable = false, columnDefinition = "boolean default false")
    private Boolean allowFirstYearInternship = false;

    @Column(name = "min_attendance_percentage", nullable = false, columnDefinition = "double default 80.0")
    private Double minAttendancePercentage = 80.0;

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
