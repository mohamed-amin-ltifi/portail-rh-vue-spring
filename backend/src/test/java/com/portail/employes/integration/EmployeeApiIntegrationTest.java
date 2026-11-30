package com.portail.employes.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portail.employes.repository.AppUserRepository;
import com.portail.employes.repository.DepartmentRepository;
import com.portail.employes.repository.EmployeeRepository;
import com.portail.employes.repository.LeaveRequestRepository;
import com.portail.employes.repository.NotificationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Full stack: HTTP -> controller -> service -> Hibernate -> database (H2 in PostgreSQL mode). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin", roles = "ADMIN")
class EmployeeApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private LeaveRequestRepository leaveRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @AfterEach
    void cleanUp() {
        leaveRepository.deleteAll();
        notificationRepository.deleteAll();
        userRepository.deleteAll();
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();
    }

    private long createDepartment(String name) throws Exception {
        String json = mvc.perform(post("/api/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private long createEmployee(String first, String email, long departmentId) throws Exception {
        String body = """
                {"firstName":"%s","lastName":"Test","email":"%s","jobTitle":"Développeur",
                 "salary":40000,"hireDate":"2022-05-01","departmentId":%d}
                """.formatted(first, email, departmentId);
        String json = mvc.perform(post("/api/employees").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    @Test
    void employeeLifecycle() throws Exception {
        long it = createDepartment("Informatique");
        long rh = createDepartment("RH");
        long id = createEmployee("Sarah", "Sarah@Entreprise.fr", it);

        mvc.perform(get("/api/employees/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("sarah@entreprise.fr"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.departmentName").value("Informatique"));

        mvc.perform(put("/api/employees/{id}", id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Sarah","lastName":"Benali","email":"sarah@entreprise.fr","jobTitle":"Lead dev",
                         "salary":55000,"hireDate":"2022-05-01","status":"ON_LEAVE","departmentId":%d}
                        """.formatted(rh)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobTitle").value("Lead dev"))
                .andExpect(jsonPath("$.departmentName").value("RH"));

        mvc.perform(get("/api/employees").param("status", "ON_LEAVE").param("departmentId", String.valueOf(rh)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].lastName").value("Benali"));

        mvc.perform(delete("/api/employees/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/employees/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailIsRejectedCaseInsensitively() throws Exception {
        long it = createDepartment("Informatique");
        createEmployee("Sarah", "sarah@entreprise.fr", it);

        mvc.perform(post("/api/employees").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Autre","lastName":"Personne","email":"SARAH@entreprise.fr",
                         "jobTitle":"Dev","hireDate":"2022-05-01"}
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void departmentWithEmployeesCannotBeDeleted() throws Exception {
        long it = createDepartment("Informatique");
        long empty = createDepartment("Vide");
        createEmployee("Sarah", "sarah@entreprise.fr", it);

        mvc.perform(delete("/api/departments/{id}", it)).andExpect(status().isConflict());
        mvc.perform(delete("/api/departments/{id}", empty)).andExpect(status().isNoContent());
    }

    @Test
    void statsReflectStoredData() throws Exception {
        long it = createDepartment("Informatique");
        createDepartment("RH");
        createEmployee("Sarah", "sarah@entreprise.fr", it);
        createEmployee("Thomas", "thomas@entreprise.fr", it);

        String json = mvc.perform(get("/api/employees/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmployees").value(2))
                .andExpect(jsonPath("$.activeEmployees").value(2))
                .andExpect(jsonPath("$.totalDepartments").value(2))
                .andExpect(jsonPath("$.averageSalary").value(40000.0))
                .andReturn().getResponse().getContentAsString();
        JsonNode byDept = objectMapper.readTree(json).get("employeesByDepartment");
        org.assertj.core.api.Assertions.assertThat(byDept.get(0).get("departmentName").asText()).isEqualTo("Informatique");
        org.assertj.core.api.Assertions.assertThat(byDept.get(0).get("count").asLong()).isEqualTo(2);
    }

    @Test
    void departmentsListIncludesEmployeeCounts() throws Exception {
        long it = createDepartment("Informatique");
        createDepartment("Finance");
        createEmployee("Sarah", "sarah@entreprise.fr", it);

        mvc.perform(get("/api/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Finance"))
                .andExpect(jsonPath("$[0].employeeCount").value(0))
                .andExpect(jsonPath("$[1].employeeCount").value(1));
    }
}
