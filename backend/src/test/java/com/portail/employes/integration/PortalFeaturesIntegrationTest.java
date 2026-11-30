package com.portail.employes.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portail.employes.model.*;
import com.portail.employes.repository.*;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Announcements, notifications, audit log, absence calendar and API docs, with real JWTs. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PortalFeaturesIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private AppUserRepository userRepository;
    @Autowired private LeaveRequestRepository leaveRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private AuditEntryRepository auditRepository;

    private Employee sarah;
    private Employee thomas;

    @BeforeEach
    void setUp() {
        Department it = departmentRepository.save(new Department("Informatique", null));
        sarah = employeeRepository.save(employee("Sarah", "Benali", it));
        thomas = employeeRepository.save(employee("Thomas", "Martin", it));
        userRepository.save(new AppUser("admin", passwordEncoder.encode("admin123"), Role.ADMIN, null));
        userRepository.save(new AppUser("sarah", passwordEncoder.encode("employe123"), Role.EMPLOYEE, sarah));
        userRepository.save(new AppUser("thomas", passwordEncoder.encode("employe123"), Role.EMPLOYEE, thomas));
    }

    @AfterEach
    void cleanUp() {
        leaveRepository.deleteAll();
        notificationRepository.deleteAll();
        announcementRepository.deleteAll();
        auditRepository.deleteAll();
        userRepository.deleteAll();
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();
    }

    private static Employee employee(String first, String last, Department d) {
        Employee e = new Employee();
        e.setFirstName(first);
        e.setLastName(last);
        e.setEmail(first.toLowerCase() + "@entreprise.fr");
        e.setJobTitle("Dev");
        e.setHireDate(LocalDate.of(2022, 1, 3));
        e.setDepartment(d);
        return e;
    }

    private String login(String username, String password) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + objectMapper.readTree(json).get("token").asText();
    }

    private static LocalDate[] nextWorkingWeek() {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        while (monday.getYear() != monday.plusDays(4).getYear() || WorkingDays.between(monday, monday.plusDays(4)) == 0) {
            monday = monday.plusWeeks(1);
        }
        return new LocalDate[]{monday, monday.plusDays(4)};
    }

    private long requestLeave(String token, String type, LocalDate start, LocalDate end) throws Exception {
        String json = mvc.perform(post("/api/leaves").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"%s\",\"startDate\":\"%s\",\"endDate\":\"%s\"}".formatted(type, start, end)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    @Test
    void announcements_readableByAllWritableByAdminPinnedFirst() throws Exception {
        String admin = login("admin", "admin123");
        String employee = login("sarah", "employe123");

        mvc.perform(post("/api/announcements").header(HttpHeaders.AUTHORIZATION, employee)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"x\",\"content\":\"y\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/announcements").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\",\"content\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());

        mvc.perform(post("/api/announcements").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Important\",\"content\":\"Épinglée\",\"category\":\"HR\",\"pinned\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorName").value("admin"));
        String json = mvc.perform(post("/api/announcements").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Plus récente\",\"content\":\"Normale\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("INFO"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(json).get("id").asLong();

        mvc.perform(get("/api/announcements").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Important", "Plus récente")));
        mvc.perform(get("/api/announcements").param("category", "HR").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(jsonPath("$.content", hasSize(1)));

        mvc.perform(put("/api/announcements/{id}", id).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Modifiée\",\"content\":\"Texte\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
        mvc.perform(delete("/api/announcements/{id}", id).header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/announcements/{id}", id).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
    }

    @Test
    void notifications_flowBetweenEmployeeAndHr() throws Exception {
        String admin = login("admin", "admin123");
        String employee = login("sarah", "employe123");
        LocalDate[] week = nextWorkingWeek();
        long leaveId = requestLeave(employee, "RTT", week[0], week[0]);

        String feed = mvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.unreadCount").value(1))
                .andExpect(jsonPath("$.items[0].message", startsWith("Nouvelle demande de congé de Sarah Benali")))
                .andExpect(jsonPath("$.items[0].link").value("/conges"))
                .andReturn().getResponse().getContentAsString();
        long notificationId = objectMapper.readTree(feed).at("/items/0/id").asLong();

        // The requester gets nothing for their own action, and cannot read HR's notifications
        mvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(jsonPath("$.unreadCount").value(0));
        mvc.perform(post("/api/notifications/{id}/read", notificationId).header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/notifications/{id}/read", notificationId).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.unreadCount").value(0))
                .andExpect(jsonPath("$.items[0].read").value(true));

        mvc.perform(post("/api/leaves/{id}/reject", leaveId).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"Réunion client\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(jsonPath("$.unreadCount").value(1))
                .andExpect(jsonPath("$.items[0].message", containsString("a été refusée : « Réunion client »")));

        mvc.perform(post("/api/notifications/read-all").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(jsonPath("$.unreadCount").value(0));
    }

    @Test
    void auditLog_recordsActionsAndFailedLoginsAndIsAdminOnly() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"Intrus\",\"password\":\"x\"}"))
                .andExpect(status().isUnauthorized());
        String admin = login("admin", "admin123");
        String employee = login("sarah", "employe123");

        mvc.perform(post("/api/departments").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Juridique\"}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/audit").header(HttpHeaders.AUTHORIZATION, employee)).andExpect(status().isForbidden());

        mvc.perform(get("/api/audit").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].action").value("CREATE"))
                .andExpect(jsonPath("$.content[0].entityType").value("Department"))
                .andExpect(jsonPath("$.content[0].actor").value("admin"))
                .andExpect(jsonPath("$.content[0].details").value("Juridique"));
        mvc.perform(get("/api/audit").param("action", "LOGIN_FAILED").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].actor").value("intrus"));
        mvc.perform(get("/api/audit").param("actor", "SARAH").param("action", "LOGIN").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void calendar_respectsRolesAndPrivacy() throws Exception {
        String admin = login("admin", "admin123");
        String sarahToken = login("sarah", "employe123");
        String thomasToken = login("thomas", "employe123");
        LocalDate[] week = nextWorkingWeek();
        long sick = requestLeave(thomasToken, "SICK", week[0], week[1]);
        requestLeave(sarahToken, "RTT", week[0], week[0]);   // stays pending
        mvc.perform(post("/api/leaves/{id}/approve", sick).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk());

        String from = week[0].withDayOfMonth(1).toString();
        String to = week[0].withDayOfMonth(1).plusDays(40).toString();

        JsonNode asSarah = objectMapper.readTree(mvc.perform(get("/api/leaves/calendar")
                        .param("from", from).param("to", to).header(HttpHeaders.AUTHORIZATION, sarahToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(asSarah).hasSize(1);   // her own pending RTT is not shown, Thomas's approved leave is
        assertThat(asSarah.get(0).get("employeeName").asText()).isEqualTo("Thomas Martin");
        assertThat(asSarah.get(0).get("type").isNull()).isTrue();   // sick leave stays private

        mvc.perform(get("/api/leaves/calendar").param("from", from).param("to", to).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.employeeName == 'Thomas Martin')].type").value("SICK"));

        mvc.perform(get("/api/leaves/calendar").param("from", from).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("'to'")));
    }

    @Test
    void holidaysAndApiDocs() throws Exception {
        String employee = login("sarah", "employe123");
        mvc.perform(get("/api/leaves/holidays").param("year", "2026").header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(11)))
                .andExpect(jsonPath("$[0].date").value("2026-01-01"))
                .andExpect(jsonPath("$[0].name").value("Jour de l'an"));

        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Portail RH — API"))
                .andExpect(jsonPath("$.paths['/api/leaves/calendar']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearer.scheme").value("bearer"));
    }
}
