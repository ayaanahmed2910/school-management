package com.school.management.attendance.service;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.assignment.repository.ClassTeacherRepository;
import com.school.management.attendance.dto.AttendanceRow;
import com.school.management.attendance.dto.AttendanceSheetRequest;
import com.school.management.attendance.dto.AttendanceSummaryRow;
import com.school.management.attendance.dto.StatusCount;
import com.school.management.attendance.entity.Attendance;
import com.school.management.attendance.entity.AttendanceStatus;
import com.school.management.attendance.repository.AttendanceRepository;
import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.user.entity.UserAccount;
import com.school.management.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ClassTeacherRepository classTeacherRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final AcademicYearRepository academicYearRepository;
    private final UserAccountRepository userAccountRepository;

    @Transactional
    public List<AttendanceRow> saveSheet(Long schoolId, Long userId, String role, AttendanceSheetRequest request) {
        SchoolClass schoolClass = schoolClassRepository.findByIdAndSchoolId(request.schoolClassId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Class", request.schoolClassId()));
        AcademicYear year = academicYearRepository.findByIdAndSchoolId(request.academicYearId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year", request.academicYearId()));
        LocalDate date = request.date();

        // Rule 1: no future dates, and the date must be inside the academic year
        if (date.isAfter(LocalDate.now())) {
            throw new BusinessRuleException("Attendance cannot be marked for a future date");
        }
        if (date.isBefore(year.getStartDate()) || date.isAfter(year.getEndDate())) {
            throw new BusinessRuleException(date + " is outside academic year " + year.getName());
        }

        // Rule 2: a teacher may mark ONLY their own class (School Admin may mark any class)
        if ("TEACHER".equals(role) && !classTeacherRepository
                .existsByTeacherUserIdAndSchoolClassIdAndAcademicYearId(userId, schoolClass.getId(), year.getId())) {
            throw new AccessDeniedException("Only the class teacher of " + schoolClass.getName() + " can mark attendance");
        }

        // the class list, as a map: enrollmentId -> Enrollment
        Map<Long, Enrollment> roster = enrollmentRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByRollNoAsc(schoolId, schoolClass.getId(), year.getId())
                .stream().collect(Collectors.toMap(Enrollment::getId, Function.identity()));

        // rows already saved for this day (if the teacher is correcting the sheet)
        Map<Long, Attendance> existing = attendanceRepository
                .findBySchoolIdAndEnrollmentSchoolClassIdAndEnrollmentAcademicYearIdAndAttendanceDate(
                        schoolId, schoolClass.getId(), year.getId(), date)
                .stream().collect(Collectors.toMap(a -> a.getEnrollment().getId(), Function.identity()));

        UserAccount markedBy = userAccountRepository.getReferenceById(userId);

        for (AttendanceSheetRequest.Entry entry : request.entries()) {
            // Rule 3: the student must be in THIS class this year
            Enrollment enrollment = roster.get(entry.enrollmentId());
            if (enrollment == null) {
                throw new BusinessRuleException("Enrollment " + entry.enrollmentId() + " is not in " + schoolClass.getName());
            }

            Attendance row = existing.get(enrollment.getId());
            if (row == null) {                       // first time today: INSERT
                row = attendanceRepository.save(Attendance.builder()
                        .school(enrollment.getSchool()).enrollment(enrollment)
                        .attendanceDate(date).status(entry.status()).markedBy(markedBy).build());
                existing.put(enrollment.getId(), row);
            } else {                                 // already marked: UPDATE
                row.setStatus(entry.status());
                row.setMarkedBy(markedBy);
            }
        }
        return sheet(schoolId, schoolClass.getId(), year.getId(), date);
    }

    // the whole class for one day; unmarked students show status = null
    public List<AttendanceRow> sheet(Long schoolId, Long classId, Long yearId, LocalDate date) {
        Map<Long, AttendanceStatus> statusByEnrollment = attendanceRepository
                .findBySchoolIdAndEnrollmentSchoolClassIdAndEnrollmentAcademicYearIdAndAttendanceDate(
                        schoolId, classId, yearId, date)
                .stream().collect(Collectors.toMap(a -> a.getEnrollment().getId(), Attendance::getStatus));

        return enrollmentRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByRollNoAsc(schoolId, classId, yearId)
                .stream()
                .map(e -> new AttendanceRow(e.getId(), e.getRollNo(),
                        e.getStudent().getUser().getFullName(), statusByEnrollment.get(e.getId())))
                .toList();
    }

    public List<AttendanceSummaryRow> summary(Long schoolId, Long classId, Long yearId,
                                              LocalDate from, LocalDate to) {
        AcademicYear year = academicYearRepository.findByIdAndSchoolId(yearId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year", yearId));

        // no dates given = the whole academic year
        LocalDate start = from != null ? from : year.getStartDate();
        LocalDate end = to != null ? to : year.getEndDate();
        if (start.isAfter(end)) {
            throw new BusinessRuleException("'from' date must be before 'to' date");
        }

        // enrollmentId -> (status -> number of days)
        Map<Long, Map<AttendanceStatus, Long>> counts = new HashMap<>();
        for (StatusCount c : attendanceRepository.countByStatus(schoolId, classId, yearId, start, end)) {
            counts.computeIfAbsent(c.getEnrollmentId(), k -> new EnumMap<>(AttendanceStatus.class))
                    .put(c.getStatus(), c.getTotal());
        }

        return enrollmentRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByRollNoAsc(schoolId, classId, yearId)
                .stream()
                .map(e -> toSummary(e, counts.getOrDefault(e.getId(), Map.of())))
                .toList();
    }

    private AttendanceSummaryRow toSummary(Enrollment e, Map<AttendanceStatus, Long> c) {
        long present = c.getOrDefault(AttendanceStatus.PRESENT, 0L);
        long absent = c.getOrDefault(AttendanceStatus.ABSENT, 0L);
        long late = c.getOrDefault(AttendanceStatus.LATE, 0L);
        long leave = c.getOrDefault(AttendanceStatus.LEAVE, 0L);
        long total = present + absent + late + leave;

        // (present + late) / total * 100, rounded to 1 decimal, e.g. 66.7
        double percent = total == 0 ? 0.0 : Math.round((present + late) * 1000.0 / total) / 10.0;

        return new AttendanceSummaryRow(e.getId(), e.getRollNo(), e.getStudent().getUser().getFullName(),
                present, absent, late, leave, total, percent);
    }
}
