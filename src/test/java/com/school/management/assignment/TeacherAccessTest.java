package com.school.management.assignment;

import com.school.management.SchoolTest;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.exam.entity.Exam;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TeacherAccessTest extends SchoolTest {

    @Test
    void teacherSeesOnlyTheirOwnClassesAndStudents() throws Exception {
        call(get(url("/classes")), teacher).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Class 5"));
        call(get(url("/students")), teacher).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("aisha"));
        call(get(url("/students")), admin).andExpect(jsonPath("$.length()").value(2));      // others see everybody
        call(get(url("/classes")), admin).andExpect(jsonPath("$.length()").value(2));
    }

    // every page about a class, a student or an exam: the own one opens, the other one is 403
    @Test
    void teacherCannotOpenAnotherClass_byChangingTheAddress() throws Exception {
        for (String page : pages(ownClass.getId(), aisha, exam)) {
            call(get(url(page)), teacher).andExpect(status().isOk());
        }
        for (String page : pages(otherClass.getId(), bilal, otherExam)) {
            call(get(url(page)), teacher).andExpect(status().isForbidden());
            call(get(url(page)), admin).andExpect(status().isOk());
        }
    }

    private List<String> pages(Long classId, Enrollment student, Exam exam) {
        String classAndYear = "?classId=" + classId + "&yearId=" + year.getId();
        return List.of("/enrollments" + classAndYear, "/attendance" + classAndYear + "&date=" + year.getStartDate(),
                "/attendance/summary" + classAndYear, "/exams" + classAndYear, "/exams/" + exam.getId(),
                "/exams/" + exam.getId() + "/subjects/" + exam.getSubjects().getFirst().getId() + "/marks",
                "/exams/" + exam.getId() + "/report-cards/" + student.getId(),
                "/exams/" + exam.getId() + "/report-cards/" + student.getId() + "/pdf",
                "/students/" + student.getStudent().getId());
    }
}
