package com.school.management.attendance.service;

import com.school.management.attendance.entity.Attendance;
import com.school.management.attendance.entity.AttendanceStatus;
import com.school.management.email.entity.EmailKind;
import com.school.management.email.service.ParentEmails;
import com.school.management.student.entity.Student;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// Tells the parents if their child is present, absent or late today
@Component
@RequiredArgsConstructor
public class AttendanceEmails {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private final ParentEmails parentEmails;

    // before = the status that was saved earlier today, or null. Call this only when the status is new or different.
    public void tell(Attendance row, AttendanceStatus before) {
        // only for today: filling in old days must not send old news
        if (!parentEmails.isReady() || !row.getAttendanceDate().equals(LocalDate.now())) {
            return;
        }
        // the family asked for the leave, so they know it already
        if (row.getStatus() == AttendanceStatus.LEAVE && before == null) {
            return;
        }
        Student student = row.getEnrollment().getStudent();
        String name = student.getUser().getFullName();
        String news = switch (row.getStatus()) {
            case PRESENT -> name + " is present";
            case ABSENT -> name + " is absent";
            case LATE -> name + " came late";
            case LEAVE -> name + " is on leave";
        };
        String day = DAY.format(row.getAttendanceDate());
        String subject = (before == null ? "" : "Correction: ") + news + " today";
        String[] text = before == null
                ? new String[]{news + " today, " + day + ", in " + row.getEnrollment().getSchoolClass().getName() + "."}
                : new String[]{"The attendance for today, " + day + ", was corrected.",
                               news + " today. This replaces our earlier message."};
        // the version grows with every change, so each correction is its own email
        parentEmails.send(student, EmailKind.ATTENDANCE, "attendance:" + row.getId() + ":" + row.getVersion(),
                subject, text, null, null);
    }
}
