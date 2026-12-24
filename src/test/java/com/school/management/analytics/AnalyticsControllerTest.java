package com.school.management.analytics;

import com.school.management.SchoolTest;
import com.school.management.attendance.entity.Attendance;
import com.school.management.attendance.entity.AttendanceStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AnalyticsControllerTest extends SchoolTest {

    @Test
    void countsAttendanceAndResults() throws Exception {
        LocalDate day = LocalDate.now().withDayOfMonth(1);
        entityManager.persist(Attendance.builder().school(school).enrollment(aisha).attendanceDate(day)
                .status(AttendanceStatus.LATE).markedBy(admin).build());
        entityManager.persist(Attendance.builder().school(school).enrollment(bilal).attendanceDate(day)
                .status(AttendanceStatus.ABSENT).markedBy(admin).build());
        giveMarks(exam, aisha, "80");
        giveMarks(otherExam, bilal, "20");                // pass is 35

        call(get(url("/analytics")), admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.attendance[0].month").value(day.toString()))
                .andExpect(jsonPath("$.attendance[0].percent").value(50.0))
                .andExpect(jsonPath("$.exams[0].students").value(2))
                .andExpect(jsonPath("$.exams[0].passed").value(1))
                .andExpect(jsonPath("$.fees.length()").value(0));
    }

    @Test
    void teachersAndParents_canNotSeeIt() throws Exception {
        call(get(url("/analytics")), teacher).andExpect(status().isForbidden());
        call(get(url("/analytics")), parent).andExpect(status().isForbidden());
    }
}
