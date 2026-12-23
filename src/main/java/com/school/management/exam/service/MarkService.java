package com.school.management.exam.service;

import com.school.management.exam.dto.MarkRow;
import com.school.management.exam.dto.MarkSheetRequest;

import java.util.List;

public interface MarkService {

    List<MarkRow> saveMarks(Long schoolId, Long examId, Long examSubjectId,
                            Long userId, String role, MarkSheetRequest request);

    List<MarkRow> marks(Long schoolId, Long examId, Long examSubjectId);
}
