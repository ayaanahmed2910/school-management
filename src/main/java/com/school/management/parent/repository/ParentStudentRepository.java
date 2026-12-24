package com.school.management.parent.repository;

import com.school.management.parent.entity.ParentStudent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParentStudentRepository extends JpaRepository<ParentStudent, Long> {

    // the parents of one student
    @EntityGraph(attributePaths = "parent")
    List<ParentStudent> findBySchoolIdAndStudentIdOrderByIdAsc(Long schoolId, Long studentId);

    // the children of one parent
    @EntityGraph(attributePaths = {"student", "student.user"})
    List<ParentStudent> findBySchoolIdAndParentIdOrderByStudentAdmissionNoAsc(Long schoolId, Long parentUserId);

    // is this student really a child of this parent?
    @EntityGraph(attributePaths = {"student", "student.user"})
    Optional<ParentStudent> findBySchoolIdAndParentIdAndStudentId(Long schoolId, Long parentUserId, Long studentId);

    boolean existsByStudentId(Long studentId);

    boolean existsByParentIdAndStudentId(Long parentUserId, Long studentId);
}
