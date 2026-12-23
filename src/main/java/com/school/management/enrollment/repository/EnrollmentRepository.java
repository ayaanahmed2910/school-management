package com.school.management.enrollment.repository;

import com.school.management.enrollment.entity.Enrollment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndAcademicYearId(Long studentId, Long academicYearId);

    boolean existsBySchoolClassIdAndAcademicYearIdAndRollNo(Long classId, Long yearId, int rollNo);

    // highest roll no used so far in this class + year (0 if none)
    @Query("""
            select coalesce(max(e.rollNo), 0) from Enrollment e
            where e.schoolClass.id = :classId and e.academicYear.id = :yearId
            """)
    int maxRollNo(Long classId, Long yearId);

    // the class list ("roster"), loading student + name in ONE query
    @EntityGraph(attributePaths = {"student", "student.user", "schoolClass", "academicYear"})
    List<Enrollment> findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByRollNoAsc(
            Long schoolId, Long classId, Long yearId);

    // one enrollment, only if it belongs to THIS school
    @EntityGraph(attributePaths = {"student", "student.user", "schoolClass", "academicYear"})
    Optional<Enrollment> findByIdAndSchoolId(Long id, Long schoolId);

    // this student's class in the current year (a student has at most one class per year)
    @EntityGraph(attributePaths = {"student", "student.user", "schoolClass", "academicYear"})
    Optional<Enrollment> findBySchoolIdAndStudentIdAndAcademicYearCurrentTrue(Long schoolId, Long studentId);
}
