package com.school.management.academic.repository;

import com.school.management.academic.entity.Term;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TermRepository extends JpaRepository<Term, Long> {

    List<Term> findByAcademicYearIdOrderByStartDateAsc(Long academicYearId);

    boolean existsByAcademicYearIdAndName(Long academicYearId, String name);

    // the overlap rule: starts before the other ends AND ends after the other starts
    @Query("""
            select count(t) > 0 from Term t
            where t.academicYear.id = :yearId
              and t.startDate <= :end
              and t.endDate >= :start
            """)
    boolean overlapsExisting(Long yearId, LocalDate start, LocalDate end);

    Optional<Term> findByIdAndSchoolId(Long id, Long schoolId);
}
