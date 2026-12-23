package com.school.management.assignment.service;

import com.school.management.assignment.dto.ClassTeacherRequest;
import com.school.management.assignment.dto.ClassTeacherResponse;
import com.school.management.assignment.dto.TeachingAssignmentRequest;
import com.school.management.assignment.dto.TeachingAssignmentResponse;

import java.util.List;

public interface AssignmentService {

    ClassTeacherResponse assignClassTeacher(Long schoolId, ClassTeacherRequest request);

    List<ClassTeacherResponse> classTeachers(Long schoolId, Long yearId);

    TeachingAssignmentResponse assignSubject(Long schoolId, TeachingAssignmentRequest request);

    List<TeachingAssignmentResponse> teachingAssignments(Long schoolId, Long classId, Long yearId);
}
