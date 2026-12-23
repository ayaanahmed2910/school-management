package com.school.management.academic.service;

import com.school.management.academic.dto.TermRequest;
import com.school.management.academic.dto.TermResponse;

import java.util.List;

public interface TermService {

    TermResponse create(Long schoolId, Long yearId, TermRequest request);

    List<TermResponse> list(Long schoolId, Long yearId);
}
