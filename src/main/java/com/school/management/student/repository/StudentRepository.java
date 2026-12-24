package com.school.management.student.repository;

import com.school.management.student.entity.Student;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    boolean existsBySchoolIdAndAdmissionNo(Long schoolId, String admissionNo);

    @EntityGraph(attributePaths = "user")          // fixes N+1: load user in the same query
    List<Student> findBySchoolIdOrderByAdmissionNoAsc(Long schoolId);

    // the students of these classes in the current year
    @EntityGraph(attributePaths = "user")
    @Query("""
            select s from Student s
            where s.school.id = :schoolId
              and exists (select 1 from Enrollment e where e.student = s
                          and e.academicYear.current = true and e.schoolClass.id in :classIds)
            order by s.admissionNo
            """)
    List<Student> findInClassesThisYear(Long schoolId, Collection<Long> classIds);

    @EntityGraph(attributePaths = "user")
    Optional<Student> findByIdAndSchoolId(Long id, Long schoolId);

    // the profile of a logged-in student
    @EntityGraph(attributePaths = "user")
    Optional<Student> findByUserIdAndSchoolId(Long userId, Long schoolId);
}
