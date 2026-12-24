package com.school.management.exam.service;

import com.school.management.enrollment.entity.Enrollment;
import com.school.management.exam.dto.ReportCard;
import com.school.management.exam.entity.Exam;

public interface ReportCardService {

    ReportCard reportCard(Long schoolId, Long examId, Long enrollmentId, Long userId, String role);

    // Without any check who is asking. Only for our own services, never for a controller.
    ReportCard build(Exam exam, Enrollment enrollment);

    void checkSameClass(Exam exam, Enrollment enrollment);
}
