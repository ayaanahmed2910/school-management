package com.school.management.assignment.repository;

import com.school.management.assignment.entity.ClassTeacher;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClassTeacherRepository extends JpaRepository<ClassTeacher, Long> {

    boolean existsBySchoolClassIdAndAcademicYearId(Long schoolClassId, Long academicYearId);

    boolean existsByTeacherIdAndAcademicYearId(Long teacherId, Long academicYearId);

    // all class teachers of one year, in class order (Class 1, Class 2, ...)
    @EntityGraph(attributePaths = {"teacher", "teacher.user", "schoolClass", "academicYear"})
    List<ClassTeacher> findBySchoolIdAndAcademicYearIdOrderBySchoolClassDisplayOrderAsc(Long schoolId, Long academicYearId);

    // is this logged-in user the class teacher of this class in this year?
    boolean existsByTeacherUserIdAndSchoolClassIdAndAcademicYearId(Long userId, Long schoolClassId, Long academicYearId);
}
