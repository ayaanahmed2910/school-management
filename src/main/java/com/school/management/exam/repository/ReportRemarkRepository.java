package com.school.management.exam.repository;

import com.school.management.exam.entity.ReportRemark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReportRemarkRepository extends JpaRepository<ReportRemark, Long> {

    Optional<ReportRemark> findByExamIdAndEnrollmentId(Long examId, Long enrollmentId);
}
