package com.school.management.assignment.repository;

import com.school.management.assignment.entity.TeachingAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeachingAssignmentRepository extends JpaRepository<TeachingAssignment, Long> {

    boolean existsBySchoolClassIdAndSubjectIdAndAcademicYearId(Long schoolClassId, Long subjectId, Long academicYearId);

    // "who teaches what in Class 5 this year", sorted by subject name
    @EntityGraph(attributePaths = {"teacher", "teacher.user", "schoolClass", "subject", "academicYear"})
    List<TeachingAssignment> findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderBySubjectNameAsc(
            Long schoolId, Long schoolClassId, Long academicYearId);

    // does this logged-in user teach this subject to this class this year?
    boolean existsByTeacherUserIdAndSchoolClassIdAndSubjectIdAndAcademicYearId(
            Long userId, Long schoolClassId, Long subjectId, Long academicYearId);
}
