package com.school.management.exam.service;

import com.school.management.exam.dto.PublishResponse;
import com.school.management.exam.dto.RemarkRequest;

public interface ResultService {

    PublishResponse publish(Long schoolId, Long examId);

    void hide(Long schoolId, Long examId);

    void saveRemark(Long schoolId, Long examId, Long enrollmentId, Long userId, RemarkRequest request);
}
