package com.school.management.exam;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Subject;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.repository.SubjectRepository;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ExamControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired SubjectRepository subjectRepository;

    School school;
    Long classId;
    Long yearId;
    Long mathsId;
    Long drawingId;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("EX01").name("Exam School").build());
        classId = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build()).getId();
        yearId = academicYearRepository.save(AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build()).getId();
        mathsId = subjectRepository.save(Subject.builder().school(school).code("MATH").name("Maths").build()).getId();
        drawingId = subjectRepository.save(Subject.builder().school(school).code("DRAW").name("Drawing").build()).getId();
    }

    RequestPostProcessor admin() {
        return jwt().jwt(t -> t.claim("role", "SCHOOL_ADMIN").claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_SCHOOL_ADMIN"));
    }

    // Maths out of 100 (pass 35) + Drawing out of 50 (pass = drawingPass)
    ResultActions createExam(String name, int drawingPass) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/exams", school.getId()).with(admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"%s","schoolClassId":%d,"academicYearId":%d,"startDate":"2026-09-15",
                         "subjects":[{"subjectId":%d,"maxMarks":100,"passMarks":35},
                                     {"subjectId":%d,"maxMarks":50,"passMarks":%d}]}
                        """.formatted(name, classId, yearId, mathsId, drawingId, drawingPass)));
    }

    @Test
    void examIsCreatedWithItsSubjects() throws Exception {
        createExam("Mid-Term", 18)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Mid-Term"))
                .andExpect(jsonPath("$.subjects.length()").value(2));
    }

    @Test
    void passMarksMoreThanMax_returns400() throws Exception {
        createExam("Mid-Term", 60).andExpect(status().isBadRequest());   // 60 > 50
    }

    @Test
    void sameExamNameTwice_returns409() throws Exception {
        createExam("Mid-Term", 18).andExpect(status().isCreated());
        createExam("mid-term", 18).andExpect(status().isConflict());     // ignores case
    }

    @Test
    void listShowsExamsOfTheClass() throws Exception {
        createExam("Mid-Term", 18);
        mockMvc.perform(get("/api/schools/{id}/exams", school.getId()).with(admin())
                        .param("classId", classId.toString()).param("yearId", yearId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].subjects.length()").value(2));
    }

    // if this delete worked, the exam list and the report cards would stop opening
    @Test
    void subjectUsedInAnExam_cannotBeDeleted() throws Exception {
        createExam("Mid-Term", 18).andExpect(status().isCreated());

        mockMvc.perform(delete("/api/schools/{id}/subjects/{sid}", school.getId(), mathsId).with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Maths is used in an exam, so it cannot be deleted"));
    }
}
