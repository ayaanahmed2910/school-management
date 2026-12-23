package com.school.management.exam.mapper;

import com.school.management.enrollment.entity.Enrollment;
import com.school.management.exam.dto.MarkRow;
import com.school.management.exam.entity.ExamSubject;
import com.school.management.exam.entity.Mark;

public class MarkMapper {
    private MarkMapper() {
    }

    // mark is null when the teacher has not entered it yet
    public static MarkRow toRow(Enrollment e, Mark m, ExamSubject paper) {
        String name = e.getStudent().getUser().getFullName();
        if (m == null) {
            return new MarkRow(e.getId(), e.getRollNo(), name, null, false, null);
        }
        boolean passed = !m.isAbsent() && m.getMarksObtained().compareTo(paper.getPassMarks()) >= 0;
        return new MarkRow(e.getId(), e.getRollNo(), name, m.getMarksObtained(), m.isAbsent(), passed);
    }
}
