package com.school.management.attendance.repository;

import com.school.management.attendance.dto.StatusCount;
import com.school.management.attendance.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    // all attendance rows of one class, one year, one day
    List<Attendance> findBySchoolIdAndEnrollmentSchoolClassIdAndEnrollmentAcademicYearIdAndAttendanceDate(
            Long schoolId, Long schoolClassId, Long academicYearId, LocalDate attendanceDate);

    // the DATABASE counts: per student, per status, between two dates
    @Query("""
            select a.enrollment.id as enrollmentId, a.status as status, count(a) as total
            from Attendance a
            where a.school.id = :schoolId
              and a.enrollment.schoolClass.id = :classId
              and a.enrollment.academicYear.id = :yearId
              and a.attendanceDate between :from and :to
            group by a.enrollment.id, a.status
            """)
    List<StatusCount> countByStatus(Long schoolId, Long classId, Long yearId, LocalDate from, LocalDate to);
}
