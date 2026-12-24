package com.school.management.attendance.service.impl;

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
import com.school.management.attendance.mapper.AttendanceMapper;
import com.school.management.attendance.repository.AttendanceRepository;
import com.school.management.attendance.service.AttendanceEmails;
import com.school.management.attendance.service.AttendanceService;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ClassTeacherRepository classTeacherRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final AcademicYearRepository academicYearRepository;
    private final UserAccountRepository userAccountRepository;
    private final AttendanceEmails attendanceEmails;

    @Override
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

        Map<Attendance, AttendanceStatus> changed = new LinkedHashMap<>();   // row -> its status before (null = new)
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
                changed.put(row, null);
            } else {                                 // already marked: UPDATE
                if (row.getStatus() != entry.status()) {
                    changed.putIfAbsent(row, row.getStatus());
                }
                row.setStatus(entry.status());
                row.setMarkedBy(markedBy);
            }
        }
        attendanceRepository.flush();                // now every row has its new version number
        changed.forEach(attendanceEmails::tell);     // emails to the parents, sent in the background
        return sheet(schoolId, schoolClass.getId(), year.getId(), date);
    }

    @Override
    public List<AttendanceRow> sheet(Long schoolId, Long classId, Long yearId, LocalDate date) {
        Map<Long, AttendanceStatus> statusByEnrollment = attendanceRepository
                .findBySchoolIdAndEnrollmentSchoolClassIdAndEnrollmentAcademicYearIdAndAttendanceDate(
                        schoolId, classId, yearId, date)
                .stream().collect(Collectors.toMap(a -> a.getEnrollment().getId(), Attendance::getStatus));

        return enrollmentRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByRollNoAsc(schoolId, classId, yearId)
                .stream()
                .map(e -> AttendanceMapper.toRow(e, statusByEnrollment.get(e.getId())))
                .toList();
    }

    @Override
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
                .map(e -> AttendanceMapper.toSummary(e, counts.getOrDefault(e.getId(), Map.of())))
                .toList();
    }
}
