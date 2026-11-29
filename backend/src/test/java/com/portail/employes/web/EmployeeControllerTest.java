package com.portail.employes.web;

import com.portail.employes.dto.EmployeeResponse;
import com.portail.employes.dto.PageResponse;
import com.portail.employes.exception.ConflictException;
import com.portail.employes.exception.ResourceNotFoundException;
import com.portail.employes.model.EmployeeStatus;
import com.portail.employes.service.EmployeeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private EmployeeService employeeService;

    private static final EmployeeResponse SARAH = new EmployeeResponse(1L, "Sarah", "Benali", "sarah@entreprise.fr",
            null, "Développeuse", new BigDecimal("48000"), LocalDate.of(2021, 3, 15), EmployeeStatus.ACTIVE, 1L, "Informatique");

    private static final String VALID_BODY = """
            {"firstName":"Sarah","lastName":"Benali","email":"sarah@entreprise.fr",
             "jobTitle":"Développeuse","salary":48000,"hireDate":"2021-03-15","departmentId":1}
            """;

    @Test
    void search_passesFiltersAndReturnsPage() throws Exception {
        when(employeeService.search(eq("ben"), eq(1L), eq(EmployeeStatus.ACTIVE), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(SARAH), 0, 10, 1, 1));

        mvc.perform(get("/api/employees").param("q", "ben").param("departmentId", "1").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].email").value("sarah@entreprise.fr"))
                .andExpect(jsonPath("$.content[0].departmentName").value("Informatique"));
    }

    @Test
    void create_returns201WithLocation() throws Exception {
        when(employeeService.create(any())).thenReturn(SARAH);

        mvc.perform(post("/api/employees").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/employees/1"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void create_returns400WithFieldErrorsForInvalidBody() throws Exception {
        String invalid = """
                {"firstName":"","lastName":"Benali","email":"pas-un-email","jobTitle":"Dev",
                 "salary":-5,"hireDate":"2999-01-01"}
                """;

        mvc.perform(post("/api/employees").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.email").value("L'email n'est pas valide"))
                .andExpect(jsonPath("$.errors.salary").exists())
                .andExpect(jsonPath("$.errors.hireDate").exists());
        verifyNoInteractions(employeeService);
    }

    @Test
    void create_returns409OnDuplicateEmail() throws Exception {
        when(employeeService.create(any())).thenThrow(new ConflictException("Un employé utilise déjà l'email sarah@entreprise.fr"));

        mvc.perform(post("/api/employees").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Un employé utilise déjà l'email sarah@entreprise.fr"));
    }

    @Test
    void findById_returns404WhenMissing() throws Exception {
        when(employeeService.findById(99L)).thenThrow(new ResourceNotFoundException("Employé introuvable : 99"));

        mvc.perform(get("/api/employees/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Employé introuvable : 99"));
    }

    @Test
    void delete_returns204() throws Exception {
        mvc.perform(delete("/api/employees/1")).andExpect(status().isNoContent());
        verify(employeeService).delete(1L);
    }
}
