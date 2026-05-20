package com.internship.management.internshipmanagementbackend.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.internship.management.internshipmanagementbackend.model.Academic_Semester;

public interface AcademicSemesterRepository extends JpaRepository<Academic_Semester, Long> {

    Optional<Academic_Semester> findByTermName(String termName);

    boolean existsByTermName(String termName);

    Optional<Academic_Semester> findFirstByActiveTrueOrderByStartDateDesc();

    List<Academic_Semester> findByActiveOrderByStartDateDesc(boolean active);

    List<Academic_Semester> findByStartDateGreaterThanEqualOrderByStartDateAsc(LocalDate date);

    // Overlap rule: existing.start <= newEnd && existing.end >= newStart
    boolean existsByStartDateLessThanEqualAndEndDateGreaterThanEqual(LocalDate newEndDate, LocalDate newStartDate);

    // Update-safe overlap check (exclude the record being updated)
    boolean existsBySemesterIdNotAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
        Long semesterId,
        LocalDate newEndDate,
        LocalDate newStartDate
    );

    @Query("SELECT s FROM Academic_Semester s WHERE :date BETWEEN s.startDate AND s.endDate")
    List<Academic_Semester> findSemestersContainingDate(@Param("date") LocalDate date);
    // Sadece AKTİF olan dönemler içinde overlap kontrolü (Yeni Dönem İçin)
    boolean existsByActiveTrueAndStartDateLessThanEqualAndEndDateGreaterThanEqual(LocalDate newEndDate, LocalDate newStartDate);

    // Sadece AKTİF olan dönemler içinde overlap kontrolü (Güncelleme İçin - Kendisi hariç)
    boolean existsBySemesterIdNotAndActiveTrueAndStartDateLessThanEqualAndEndDateGreaterThanEqual(Long semesterId, LocalDate newEndDate, LocalDate newStartDate);
}
