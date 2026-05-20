package com.internship.management.internshipmanagementbackend.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterListResponse;
import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterRequest;
import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterResponse;
import com.internship.management.internshipmanagementbackend.model.Academic_Semester;
import com.internship.management.internshipmanagementbackend.repository.AcademicSemesterRepository;

@Service
public class AcademicSemesterService {

    private final AcademicSemesterRepository academicSemesterRepository;
    private final SystemRuleService systemRuleService;

    public AcademicSemesterService(AcademicSemesterRepository academicSemesterRepository, SystemRuleService systemRuleService) {
        this.academicSemesterRepository = academicSemesterRepository;
        this.systemRuleService = systemRuleService;
    }

    @Transactional
    public AcademicSemesterResponse createSemester(AcademicSemesterRequest request) {
        validateCreateRequest(request);

        Academic_Semester semester = new Academic_Semester();
        semester.setTermName(normalizeRequiredText("term_name", request.getTerm_name()));
        semester.setStartDate(requireDate("start_date", request.getStart_date()));
        semester.setEndDate(requireDate("end_date", request.getEnd_date()));
        semester.setDeadline(requireDate("deadline", request.getDeadline()));
        semester.setActive(Boolean.TRUE.equals(request.getActive()));

        validateDateRange(semester.getStartDate(), semester.getEndDate(), semester.getDeadline());
        validateNoOverlappingSemester(semester.getStartDate(), semester.getEndDate());

        Academic_Semester saved = academicSemesterRepository.save(semester);

        if (saved.isActive()) {
            deactivateOtherSemesters(saved.getSemesterId());
        }

        return toResponse(saved);
    }

    @Transactional
    public AcademicSemesterResponse updateSemester(Long semesterId, AcademicSemesterRequest request) {
        validateUpdateRequest(semesterId, request);

        Academic_Semester semester = findSemester(semesterId);
        String normalizedTermName = normalizeRequiredText("term_name", request.getTerm_name());

        if (!semester.getTermName().equals(normalizedTermName)
            && academicSemesterRepository.existsByTermName(normalizedTermName)) {
            throw new IllegalArgumentException("term_name already exists.");
        }

        semester.setTermName(normalizedTermName);
        semester.setStartDate(requireDate("start_date", request.getStart_date()));
        semester.setEndDate(requireDate("end_date", request.getEnd_date()));
        semester.setDeadline(requireDate("deadline", request.getDeadline()));

        if (request.getActive() != null) {
            semester.setActive(request.getActive());
        }

        validateDateRange(semester.getStartDate(), semester.getEndDate(), semester.getDeadline());
        validateNoOverlappingSemesterForUpdate(
            semester.getSemesterId(),
            semester.getStartDate(),
            semester.getEndDate()
        );

        Academic_Semester saved = academicSemesterRepository.save(semester);

        if (saved.isActive()) {
            deactivateOtherSemesters(saved.getSemesterId());
        }

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public AcademicSemesterResponse getSemester(Long semesterId) {
        return toResponse(findSemester(semesterId));
    }

    @Transactional(readOnly = true)
    public AcademicSemesterListResponse listSemesters(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);

        Page<Academic_Semester> semesterPage = academicSemesterRepository.findAll(
            PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "startDate"))
        );

        List<AcademicSemesterResponse> semesterResponses = semesterPage.getContent().stream()
            .map(this::toResponse)
            .toList();

        return new AcademicSemesterListResponse(
            semesterPage.getTotalElements(),
            semesterPage.getNumber(),
            semesterPage.getSize(),
            semesterResponses
        );
    }

    @Transactional(readOnly = true)
    public AcademicSemesterResponse getCurrentActiveSemester() {
        Academic_Semester semester = academicSemesterRepository.findFirstByActiveTrueOrderByStartDateDesc()
            .orElseThrow(() -> new NoSuchElementException("No active semester found."));
        return toResponse(semester);
    }

    @Transactional
    public AcademicSemesterResponse activateSemester(Long semesterId) {
        Academic_Semester semester = findSemester(semesterId);
        semester.setActive(true);
        Academic_Semester saved = academicSemesterRepository.save(semester);
        deactivateOtherSemesters(saved.getSemesterId());
        return toResponse(saved);
    }

    @Transactional
    public AcademicSemesterResponse deactivateSemester(Long semesterId) {
        Academic_Semester semester = findSemester(semesterId);
        semester.setActive(false);
        return toResponse(academicSemesterRepository.save(semester));
    }

    @Transactional
    public void deleteSemester(Long semesterId) {
        Academic_Semester semester = findSemester(semesterId);
        academicSemesterRepository.delete(semester);
    }

    private void validateCreateRequest(AcademicSemesterRequest request) {
        String termName = normalizeRequiredText("term_name", request.getTerm_name());
        if (academicSemesterRepository.existsByTermName(termName)) {
            throw new IllegalArgumentException("term_name already exists.");
        }

        requireDate("start_date", request.getStart_date());
        requireDate("end_date", request.getEnd_date());
        requireDate("deadline", request.getDeadline());
    }

    private void validateUpdateRequest(Long semesterId, AcademicSemesterRequest request) {
        if (semesterId == null) {
            throw new IllegalArgumentException("semester_id is required.");
        }
        normalizeRequiredText("term_name", request.getTerm_name());
        requireDate("start_date", request.getStart_date());
        requireDate("end_date", request.getEnd_date());
        requireDate("deadline", request.getDeadline());
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate, LocalDate deadline) {
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("end_date cannot be before start_date.");
        }
        
        long daysBetween = ChronoUnit.DAYS.between(startDate, endDate);
        int requiredMinDays = systemRuleService.getRules().getMinDays();
        if (daysBetween < requiredMinDays) {
            throw new IllegalArgumentException("The semester duration must be at least " + requiredMinDays + " days.");
        }

        if (!deadline.isAfter(endDate)) {
            throw new IllegalArgumentException("deadline must be after end_date.");
        }
    }

    // BUKODU ESKİSİYLE TAMAMEN DEĞİŞTİR
private void validateNoOverlappingSemester(LocalDate startDate, LocalDate endDate) {
    // Sadece aktif olan dönemler içinde çakışma (overlap) kontrolü yapar
    boolean overlapExists = academicSemesterRepository
        .existsByActiveTrueAndStartDateLessThanEqualAndEndDateGreaterThanEqual(endDate, startDate);
    if (overlapExists) {
        throw new IllegalArgumentException("Semester dates overlap with the CURRENT ACTIVE semester.");
    }
}

// BU KODU DA ESKİSİYLE TAMAMEN DEĞİŞTİR
private void validateNoOverlappingSemesterForUpdate(Long semesterId, LocalDate startDate, LocalDate endDate) {
    // Güncelleme yaparken de sadece diğer aktif dönemleri kontrol eder
    boolean overlapExists = academicSemesterRepository
        .existsBySemesterIdNotAndActiveTrueAndStartDateLessThanEqualAndEndDateGreaterThanEqual(semesterId, endDate, startDate);
    if (overlapExists) {
        throw new IllegalArgumentException("Semester dates overlap with the CURRENT ACTIVE semester.");
    }
}

    private void deactivateOtherSemesters(Long activeSemesterId) {
        List<Academic_Semester> activeSemesters = academicSemesterRepository.findByActiveOrderByStartDateDesc(true);
        for (Academic_Semester semester : activeSemesters) {
            if (!semester.getSemesterId().equals(activeSemesterId)) {
                semester.setActive(false);
                academicSemesterRepository.save(semester);
            }
        }
    }

    private Academic_Semester findSemester(Long semesterId) {
        if (semesterId == null) {
            throw new IllegalArgumentException("semester_id is required.");
        }
        return academicSemesterRepository.findById(semesterId)
            .orElseThrow(() -> new NoSuchElementException("Academic semester not found."));
    }

    private String normalizeRequiredText(String fieldName, String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }

    private LocalDate requireDate(String fieldName, LocalDate value) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value;
    }

    private AcademicSemesterResponse toResponse(Academic_Semester semester) {
        return new AcademicSemesterResponse(
            semester.getSemesterId(),
            semester.getTermName(),
            semester.getStartDate(),
            semester.getEndDate(),
            semester.getDeadline(),
            semester.isActive()
        );
    }
}
