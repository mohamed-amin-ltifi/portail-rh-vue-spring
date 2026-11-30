package com.portail.employes.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portail.employes.model.*;
import com.portail.employes.repository.AppUserRepository;
import com.portail.employes.repository.DepartmentRepository;
import com.portail.employes.repository.EmployeeRepository;
import com.portail.employes.repository.LeaveRequestRepository;
import com.portail.employes.repository.NotificationRepository;
import com.portail.employes.service.WorkingDays;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** End-to-end with real JWTs: login, role-based access and the full leave workflow. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndLeaveIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private AppUserRepository userRepository;
    @Autowired private LeaveRequestRepository leaveRepository;
    @Autowired private NotificationRepository notificationRepository;

    private Employee sarah;

    @BeforeEach
    void setUp() {
        Department it = departmentRepository.save(new Department("Informatique", null));
        sarah = new Employee();
        sarah.setFirstName("Sarah");
        sarah.setLastName("Benali");
        sarah.setEmail("sarah@entreprise.fr");
        sarah.setJobTitle("Développeuse");
        sarah.setSalary(new BigDecimal("48000"));
        sarah.setHireDate(LocalDate.of(2021, 3, 15));
        sarah.setDepartment(it);
        sarah = employeeRepository.save(sarah);
        userRepository.save(new AppUser("admin", passwordEncoder.encode("admin123"), Role.ADMIN, null));
        userRepository.save(new AppUser("sarah", passwordEncoder.encode("employe123"), Role.EMPLOYEE, sarah));
    }

    @AfterEach
    void cleanUp() {
        leaveRepository.deleteAll();
        notificationRepository.deleteAll();
        userRepository.deleteAll();
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();
    }

    private String login(String username, String password) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + objectMapper.readTree(json).get("token").asText();
    }

    /** Next Monday–Friday window that stays within the current year and contains working days. */
    private static LocalDate[] nextWorkingWeek() {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        while (monday.getYear() != monday.plusDays(4).getYear() || WorkingDays.between(monday, monday.plusDays(4)) == 0) {
            monday = monday.plusWeeks(1);
        }
        return new LocalDate[]{monday, monday.plusDays(4)};
    }

    @Test
    void loginReturnsTokenAndUserInfo() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"SARAH\",\"password\":\"employe123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.user.employeeId").value(sarah.getId()))
                .andExpect(jsonPath("$.user.displayName").value("Sarah Benali"));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"sarah\",\"password\":\"nope\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Identifiant ou mot de passe incorrect"));
    }

    @Test
    void apiRequiresValidToken() throws Exception {
        mvc.perform(get("/api/employees")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/employees").header(HttpHeaders.AUTHORIZATION, "Bearer forged.token.value"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rolesControlAccessAndSalaryVisibility() throws Exception {
        String employee = login("sarah", "employe123");
        String admin = login("admin", "admin123");

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(jsonPath("$.username").value("sarah"));
        mvc.perform(get("/api/employees/{id}", sarah.getId()).header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salary").doesNotExist());
        mvc.perform(get("/api/employees/{id}", sarah.getId()).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.salary").value(48000.0));
        mvc.perform(delete("/api/employees/{id}", sarah.getId()).header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/employees/export").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"Benali\";\"Sarah\"")));
    }

    @Test
    void leaveWorkflow() throws Exception {
        String employee = login("sarah", "employe123");
        String admin = login("admin", "admin123");
        LocalDate[] week = nextWorkingWeek();
        int days = WorkingDays.between(week[0], week[1]);

        String json = mvc.perform(post("/api/leaves").header(HttpHeaders.AUTHORIZATION, employee)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"PAID_LEAVE\",\"startDate\":\"%s\",\"endDate\":\"%s\"}".formatted(week[0], week[1])))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.workingDays").value(days))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(json).get("id").asLong();

        // Same period again -> overlap
        mvc.perform(post("/api/leaves").header(HttpHeaders.AUTHORIZATION, employee)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"RTT\",\"startDate\":\"%s\",\"endDate\":\"%s\"}".formatted(week[0], week[0])))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/leaves/balance").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(jsonPath("$.pending").value(days))
                .andExpect(jsonPath("$.remaining").value(25 - days));

        // Employee cannot approve their own request
        mvc.perform(post("/api/leaves/{id}/approve", id).header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/employees/stats").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.pendingLeaveRequests").value(1));

        mvc.perform(post("/api/leaves/{id}/approve", id).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"OK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decidedBy").value("admin"));

        mvc.perform(get("/api/leaves/balance").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(jsonPath("$.taken").value(days))
                .andExpect(jsonPath("$.pending").value(0));

        mvc.perform(get("/api/leaves").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].employeeName").value("Sarah Benali"));

        mvc.perform(post("/api/leaves/{id}/cancel", id).header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void adminCreatesAccountAndNewUserCanLogIn() throws Exception {
        Employee lucas = new Employee();
        lucas.setFirstName("Lucas");
        lucas.setLastName("Bernard");
        lucas.setEmail("lucas@entreprise.fr");
        lucas.setJobTitle("Dev");
        lucas.setHireDate(LocalDate.of(2023, 1, 2));
        lucas = employeeRepository.save(lucas);
        String admin = login("admin", "admin123");

        mvc.perform(get("/api/employees/{id}/account", lucas.getId()).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/employees/{id}/account", lucas.getId()).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"sarah\",\"password\":\"motdepasse1\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/employees/{id}/account", lucas.getId()).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"Lucas.Bernard\",\"password\":\"motdepasse1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("lucas.bernard"))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"));

        login("lucas.bernard", "motdepasse1");
    }

    @Test
    void userCanChangePassword() throws Exception {
        String employee = login("sarah", "employe123");

        mvc.perform(put("/api/auth/password").header(HttpHeaders.AUTHORIZATION, employee)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"mauvais\",\"newPassword\":\"nouveau-mdp\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/auth/password").header(HttpHeaders.AUTHORIZATION, employee)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"employe123\",\"newPassword\":\"nouveau-mdp\"}"))
                .andExpect(status().isNoContent());

        login("sarah", "nouveau-mdp");
    }

    @Test
    void deletingEmployeeRemovesTheirLeavesAndAccount() throws Exception {
        String employee = login("sarah", "employe123");
        LocalDate[] week = nextWorkingWeek();
        mvc.perform(post("/api/leaves").header(HttpHeaders.AUTHORIZATION, employee)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"RTT\",\"startDate\":\"%s\",\"endDate\":\"%s\"}".formatted(week[0], week[1])))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/employees/{id}", sarah.getId()).header(HttpHeaders.AUTHORIZATION, login("admin", "admin123")))
                .andExpect(status().isNoContent());

        org.assertj.core.api.Assertions.assertThat(leaveRepository.count()).isZero();
        org.assertj.core.api.Assertions.assertThat(userRepository.findByUsernameIgnoreCase("sarah")).isEmpty();
    }
}
