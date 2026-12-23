package com.school.management.fee.repository;

import com.school.management.fee.entity.FeeStructure;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, Long> {

    boolean existsBySchoolClassIdAndAcademicYearIdAndFeeTypeIgnoreCase(Long schoolClassId, Long academicYearId, String feeType);

    @EntityGraph(attributePaths = {"schoolClass", "academicYear"})
    List<FeeStructure> findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByFeeTypeAsc(
            Long schoolId, Long schoolClassId, Long academicYearId);

    @EntityGraph(attributePaths = {"schoolClass", "academicYear"})
    Optional<FeeStructure> findByIdAndSchoolId(Long id, Long schoolId);
}
