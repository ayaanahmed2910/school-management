package com.school.management.assignment.repository;

import com.school.management.assignment.entity.TeachingAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Set;

public interface TeachingAssignmentRepository extends JpaRepository<TeachingAssignment, Long> {

    boolean existsBySchoolClassIdAndSubjectIdAndAcademicYearId(Long schoolClassId, Long subjectId, Long academicYearId);

    // "who teaches what in Class 5 this year", sorted by subject name
    @EntityGraph(attributePaths = {"teacher", "teacher.user", "schoolClass", "subject", "academicYear"})
    List<TeachingAssignment> findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderBySubjectNameAsc(
            Long schoolId, Long schoolClassId, Long academicYearId);

    // does this logged-in user teach this subject to this class this year?
    boolean existsByTeacherUserIdAndSchoolClassIdAndSubjectIdAndAcademicYearId(
            Long userId, Long schoolClassId, Long subjectId, Long academicYearId);

    // own class = class teacher of it, or teaches a subject to it
    @Query("""
            select count(c) > 0 from SchoolClass c
            where c.id = :classId
              and (exists (select 1 from ClassTeacher t where t.schoolClass = c
                           and t.academicYear.id = :yearId and t.teacher.user.id = :userId)
                   or exists (select 1 from TeachingAssignment a where a.schoolClass = c
                              and a.academicYear.id = :yearId and a.teacher.user.id = :userId))
            """)
    boolean isOwnClass(Long userId, Long classId, Long yearId);

    // the same rule, for every class of the current year
    @Query("""
            select c.id from SchoolClass c
            where c.school.id = :schoolId
              and (exists (select 1 from ClassTeacher t where t.schoolClass = c
                           and t.academicYear.current = true and t.teacher.user.id = :userId)
                   or exists (select 1 from TeachingAssignment a where a.schoolClass = c
                              and a.academicYear.current = true and a.teacher.user.id = :userId))
            """)
    Set<Long> ownClassIds(Long schoolId, Long userId);
}
