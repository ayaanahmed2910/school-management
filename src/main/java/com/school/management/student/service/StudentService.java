package com.school.management.student.service;

import com.school.management.student.dto.CreateStudentRequest;
import com.school.management.student.dto.StudentResponse;
import com.school.management.student.dto.UpdateStudentRequest;

import java.util.List;

public interface StudentService {

    StudentResponse create(Long schoolId, CreateStudentRequest request);

    List<StudentResponse> list(Long schoolId);

    StudentResponse get(Long schoolId, Long id);

    StudentResponse update(Long schoolId, Long id, UpdateStudentRequest request);
}
