package com.school.management.exam.repository;

import com.school.management.exam.entity.Exam;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    boolean existsBySchoolClassIdAndAcademicYearIdAndNameIgnoreCase(Long schoolClassId, Long academicYearId, String name);

    // exams + their subjects in ONE query (no N+1)
    @EntityGraph(attributePaths = {"schoolClass", "academicYear", "subjects", "subjects.subject"})
    List<Exam> findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByStartDateAsc(
            Long schoolId, Long schoolClassId, Long academicYearId);

    @EntityGraph(attributePaths = {"schoolClass", "academicYear", "subjects", "subjects.subject"})
    Optional<Exam> findByIdAndSchoolId(Long id, Long schoolId);
}
