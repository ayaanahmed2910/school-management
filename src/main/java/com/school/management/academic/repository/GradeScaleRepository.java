package com.school.management.academic.repository;

import com.school.management.academic.entity.GradeScale;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface GradeScaleRepository extends JpaRepository<GradeScale, Long> {

    List<GradeScale> findBySchoolIdOrderByMinPercentDesc(Long schoolId);

    boolean existsBySchoolIdAndGrade(Long schoolId, String grade);

    boolean existsBySchoolIdAndMinPercent(Long schoolId, BigDecimal minPercent);

    // "the highest minimum that is <= the score"
    Optional<GradeScale> findFirstBySchoolIdAndMinPercentLessThanEqualOrderByMinPercentDesc(
            Long schoolId, BigDecimal percent);
}
