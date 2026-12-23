package com.school.management.exam.repository;

import com.school.management.exam.entity.Mark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MarkRepository extends JpaRepository<Mark, Long> {

    List<Mark> findByExamSubjectId(Long examSubjectId);

    // all marks of one student in one exam
    List<Mark> findByEnrollmentIdAndExamSubjectExamId(Long enrollmentId, Long examId);
}
