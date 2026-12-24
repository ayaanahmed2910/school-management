package com.school.management.exam.mapper;

import com.school.management.exam.dto.ExamResponse;
import com.school.management.exam.dto.ExamSubjectResponse;
import com.school.management.exam.entity.Exam;

import java.util.List;

public class ExamMapper {
    private ExamMapper() {
    }

    public static ExamResponse toResponse(Exam e) {
        List<ExamSubjectResponse> subjects = e.getSubjects().stream()
                .map(s -> new ExamSubjectResponse(s.getId(), s.getSubject().getId(), s.getSubject().getName(),
                        s.getMaxMarks(), s.getPassMarks()))
                .toList();
        return new ExamResponse(e.getId(), e.getName(), e.getStartDate(),
                e.getSchoolClass().getId(), e.getSchoolClass().getName(),
                e.getAcademicYear().getId(), e.getAcademicYear().getName(), subjects, e.getPublishedAt());
    }
}
