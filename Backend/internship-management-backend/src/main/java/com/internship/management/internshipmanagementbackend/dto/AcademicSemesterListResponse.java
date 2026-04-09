package com.internship.management.internshipmanagementbackend.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class AcademicSemesterListResponse {

	private Long total;

	private Integer page;

	private Integer size;

	private List<AcademicSemesterResponse> semesters;
}
