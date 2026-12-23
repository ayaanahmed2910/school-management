package com.school.management.teacher.service;

import com.school.management.teacher.dto.CreateTeacherRequest;
import com.school.management.teacher.dto.TeacherResponse;
import com.school.management.teacher.dto.UpdateTeacherRequest;

import java.util.List;

public interface TeacherService {

    TeacherResponse create(Long schoolId, CreateTeacherRequest request);

    List<TeacherResponse> list(Long schoolId);

    TeacherResponse get(Long schoolId, Long id);

    TeacherResponse update(Long schoolId, Long id, UpdateTeacherRequest request);
}
