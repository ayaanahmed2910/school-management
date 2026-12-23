package com.school.management.academic.service;

import com.school.management.academic.dto.SubjectRequest;
import com.school.management.academic.dto.SubjectResponse;
import com.school.management.academic.dto.SubjectUpdateRequest;

import java.util.List;

public interface SubjectService {

    SubjectResponse create(Long schoolId, SubjectRequest request);

    List<SubjectResponse> list(Long schoolId);

    SubjectResponse get(Long schoolId, Long id);

    SubjectResponse update(Long schoolId, Long id, SubjectUpdateRequest request);

    void delete(Long schoolId, Long id);
}
