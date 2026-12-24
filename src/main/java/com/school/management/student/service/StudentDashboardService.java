package com.school.management.student.service;

import com.school.management.student.dto.StudentDashboardResponse;

public interface StudentDashboardService {

    // userId = the logged-in student, taken from the token
    StudentDashboardResponse dashboard(Long schoolId, Long userId);

    // the same dashboard, for a parent who looks at one child
    StudentDashboardResponse childDashboard(Long schoolId, Long parentUserId, Long studentId);
}
