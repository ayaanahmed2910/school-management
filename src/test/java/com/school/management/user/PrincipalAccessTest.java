package com.school.management.user;

import com.school.management.exam.controller.ResultController;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PrincipalAccessTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping allApis;

    Long schoolId;
    Long otherSchoolId;

    @BeforeEach
    void setUp() {
        schoolId = schoolRepository.save(School.builder().code("PR01").name("Principal School").build()).getId();
        otherSchoolId = schoolRepository.save(School.builder().code("PR02").name("Other School").build()).getId();
    }

    RequestPostProcessor as(String role) {
        return jwt().jwt(t -> t.claim("role", role).claim("schoolId", schoolId))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void schoolAdminCreatesAPrincipal() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/users", schoolId).with(as("SCHOOL_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(user("PRINCIPAL")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PRINCIPAL"));
    }

    @Test
    void principalSeesTheirSchool_butNotAnother() throws Exception {
        for (String page : new String[]{"students", "teachers", "users"}) {
            mockMvc.perform(get("/api/schools/{id}/" + page, schoolId).with(as("PRINCIPAL"))).andExpect(status().isOk());
            mockMvc.perform(get("/api/schools/{id}/" + page, otherSchoolId).with(as("PRINCIPAL"))).andExpect(status().isForbidden());
        }
    }

    @Test
    void principalCannotCreateUsers_returns403() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/users", schoolId).with(as("PRINCIPAL"))
                        .contentType(MediaType.APPLICATION_JSON).content(user("ACCOUNTANT")))
                .andExpect(status().isForbidden());
    }

    // Looks at EVERY API, so a new one can't give the principal write access by mistake.
    // Only the results are decided by the principal: publish, hide and remarks.
    @Test
    void principalChangesNothing_exceptTheResults() {
        allApis.getHandlerMethods().forEach((mapping, method) -> {
            Set<RequestMethod> methods = mapping.getMethodsCondition().getMethods();
            boolean ours = method.getBeanType().getPackageName().startsWith("com.school.management");
            boolean login = method.getBeanType().getPackageName().contains(".auth");
            boolean results = method.getBeanType() == ResultController.class;
            if (!ours || login || results || methods.contains(RequestMethod.GET)) {
                return;
            }
            PreAuthorize rule = method.getMethodAnnotation(PreAuthorize.class);
            assertThat(rule).as("rule of %s", method).isNotNull();
            assertThat(rule.value()).as("rule of %s", method).contains("Role(").doesNotContain("PRINCIPAL");
        });
    }

    String user(String role) {
        return "{\"email\":\"new.person@test.com\",\"fullName\":\"New Person\",\"password\":\"Secret@123\",\"role\":\"%s\"}"
                .formatted(role);
    }
}
