package com.school.management.school.service;

import com.school.management.school.dto.SchoolRequest;
import com.school.management.school.dto.SchoolResponse;
import com.school.management.school.dto.SchoolUpdateRequest;

import java.util.List;

public interface SchoolService {

    SchoolResponse create(SchoolRequest request);

    List<SchoolResponse> list();

    SchoolResponse get(Long id);

    SchoolResponse update(Long id, SchoolUpdateRequest request);
}
