package com.school.management.exam.service;

import com.school.management.exam.dto.ExamRequest;
import com.school.management.exam.dto.ExamResponse;

import java.util.List;

public interface ExamService {

    ExamResponse create(Long schoolId, ExamRequest request);

    List<ExamResponse> list(Long schoolId, Long classId, Long yearId);

    ExamResponse get(Long schoolId, Long examId);
}
