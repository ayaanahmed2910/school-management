package com.school.management.student.dto;

import com.school.management.attendance.dto.AttendanceSummaryRow;
import com.school.management.enrollment.dto.EnrollmentResponse;
import com.school.management.exam.dto.ExamResponse;
import com.school.management.fee.dto.FeeInvoiceResponse;

import java.util.List;

// everything a student sees after login, for the current academic year
// enrollment and attendance are null when the student has no class yet
public record StudentDashboardResponse(String fullName, String admissionNo,
                                       EnrollmentResponse enrollment,
                                       AttendanceSummaryRow attendance,
                                       List<ExamResponse> exams,
                                       List<FeeInvoiceResponse> bills) {
}
