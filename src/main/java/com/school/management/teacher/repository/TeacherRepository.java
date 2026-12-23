package com.school.management.teacher.repository;

import com.school.management.teacher.entity.Teacher;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    boolean existsBySchoolIdAndEmployeeNo(Long schoolId, String employeeNo);

    @EntityGraph(attributePaths = "user")
    List<Teacher> findBySchoolIdOrderByEmployeeNoAsc(Long schoolId);

    @EntityGraph(attributePaths = "user")
    Optional<Teacher> findByIdAndSchoolId(Long id, Long schoolId);
}
