package com.school.management.exam.service;

import com.school.management.exam.dto.ReportCard;

public interface ReportCardService {

    ReportCard reportCard(Long schoolId, Long examId, Long enrollmentId, Long userId, String role);
}
