package com.portail.employes.web;

import com.portail.employes.dto.*;
import com.portail.employes.model.EmployeeStatus;
import com.portail.employes.service.AccountService;
import com.portail.employes.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.nio.charset.StandardCharsets;

import static com.portail.employes.security.SecurityUtils.isAdmin;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final AccountService accountService;

    public EmployeeController(EmployeeService employeeService, AccountService accountService) {
        this.employeeService = employeeService;
        this.accountService = accountService;
    }

    @GetMapping
    public PageResponse<EmployeeResponse> search(
            Authentication auth,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) EmployeeStatus status,
            @PageableDefault(size = 10, sort = "lastName", direction = Sort.Direction.ASC) Pageable pageable) {
        PageResponse<EmployeeResponse> page = employeeService.search(q, departmentId, status, pageable);
        return isAdmin(auth) ? page : page.map(EmployeeResponse::withoutSalary);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) Long departmentId,
                                         @RequestParam(required = false) EmployeeStatus status) {
        byte[] body = employeeService.exportCsv(q, departmentId, status).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("employes.csv").build().toString())
                .body(body);
    }

    @GetMapping("/stats")
    public StatsResponse stats(Authentication auth) {
        StatsResponse stats = employeeService.stats();
        return isAdmin(auth) ? stats : stats.withoutSalary();
    }

    @GetMapping("/{id}")
    public EmployeeResponse findById(Authentication auth, @PathVariable Long id) {
        EmployeeResponse employee = employeeService.findById(id);
        return isAdmin(auth) ? employee : employee.withoutSalary();
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse created = employeeService.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                        .path("/{id}").buildAndExpand(created.id()).toUri())
                .body(created);
    }

    @PutMapping("/{id}")
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return employeeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        employeeService.delete(id);
    }

    @GetMapping("/{id}/account")
    public AccountResponse account(@PathVariable Long id) {
        return accountService.findByEmployee(id);
    }

    @PostMapping("/{id}/account")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(@PathVariable Long id, @Valid @RequestBody AccountRequest request) {
        return accountService.create(id, request);
    }
}
