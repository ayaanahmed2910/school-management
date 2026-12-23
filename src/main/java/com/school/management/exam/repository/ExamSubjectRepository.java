package com.school.management.exam.repository;

import com.school.management.exam.entity.ExamSubject;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExamSubjectRepository extends JpaRepository<ExamSubject, Long> {

    // the paper must belong to THIS exam in THIS school
    @EntityGraph(attributePaths = {"exam", "exam.schoolClass", "exam.academicYear", "subject"})
    Optional<ExamSubject> findByIdAndExamIdAndSchoolId(Long id, Long examId, Long schoolId);

    // is this subject a paper in any exam?
    boolean existsBySubjectId(Long subjectId);
}
