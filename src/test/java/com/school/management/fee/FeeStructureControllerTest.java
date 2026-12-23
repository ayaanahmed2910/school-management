package com.school.management.fee;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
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
class FeeStructureControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;

    School school;
    Long classId;
    Long yearId;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("FS01").name("Fee School").build());
        classId = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build()).getId();
        yearId = academicYearRepository.save(AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build()).getId();
    }

    RequestPostProcessor as(String role) {
        return jwt().jwt(t -> t.claim("role", role).claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    ResultActions createFee(String role, String feeType, String amount) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/fee-structures", school.getId()).with(as(role))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"schoolClassId\":%d,\"academicYearId\":%d,\"feeType\":\"%s\",\"amountPerTerm\":%s}"
                        .formatted(classId, yearId, feeType, amount)));
    }

    @Test
    void accountantCreatesFee() throws Exception {
        createFee("ACCOUNTANT", "Tuition", "5000.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.feeType").value("Tuition"))
                .andExpect(jsonPath("$.className").value("Class 5"));
    }

    @Test
    void sameFeeTypeTwice_returns409() throws Exception {
        createFee("SCHOOL_ADMIN", "Tuition", "5000").andExpect(status().isCreated());
        createFee("SCHOOL_ADMIN", "tuition", "6000").andExpect(status().isConflict());   // ignores case
    }

    @Test
    void teacherCannotCreateFee_returns403() throws Exception {
        createFee("TEACHER", "Tuition", "5000").andExpect(status().isForbidden());
    }

    @Test
    void listIsSortedAndPriceCanChange() throws Exception {
        createFee("ACCOUNTANT", "Transport", "1500");
        String body = createFee("ACCOUNTANT", "Tuition", "5000").andReturn().getResponse().getContentAsString();
        Long tuitionId = Long.valueOf(body.replaceAll(".*\"id\":(\\d+).*", "$1"));   // read the id from the JSON

        mockMvc.perform(put("/api/schools/{s}/fee-structures/{id}", school.getId(), tuitionId).with(as("ACCOUNTANT"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amountPerTerm\":5500}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/schools/{id}/fee-structures", school.getId()).with(as("ACCOUNTANT"))
                        .param("classId", classId.toString()).param("yearId", yearId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].feeType").value("Transport"))      // T-r before T-u
                .andExpect(jsonPath("$[1].amountPerTerm").value(5500));
    }
}
