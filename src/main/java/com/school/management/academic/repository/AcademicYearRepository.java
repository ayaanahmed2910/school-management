package com.school.management.academic.repository;

import com.school.management.academic.entity.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {

    List<AcademicYear> findBySchoolIdOrderByStartDateDesc(Long schoolId);

    Optional<AcademicYear> findByIdAndSchoolId(Long id, Long schoolId);

    boolean existsBySchoolIdAndName(Long schoolId, String name);

    // switch OFF "current" for every year of this school
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update AcademicYear y set y.current = false where y.school.id = :schoolId")
    void clearCurrent(Long schoolId);
}
