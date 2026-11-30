package com.portail.employes.web;

import com.portail.employes.dto.*;
import com.portail.employes.model.LeaveStatus;
import com.portail.employes.service.LeaveService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    /** Administrators see every request; employees only see their own. */
    @GetMapping
    public PageResponse<LeaveResponse> search(
            Authentication auth,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) LeaveStatus status,
            @PageableDefault(size = 10, sort = "startDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return leaveService.search(auth.getName(), employeeId, status, pageable);
    }

    /** Absence calendar for a period (max 62 days). */
    @GetMapping("/calendar")
    public List<CalendarEntry> calendar(Authentication auth,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                        @RequestParam(required = false) Long departmentId) {
        return leaveService.calendar(auth.getName(), from, to, departmentId);
    }

    @GetMapping("/holidays")
    public List<PublicHoliday> holidays(@RequestParam int year) {
        return leaveService.holidays(year);
    }

    @GetMapping("/balance")
    public LeaveBalance balance(Authentication auth,
                                @RequestParam(required = false) Long employeeId,
                                @RequestParam(required = false) Integer year) {
        return leaveService.balance(auth.getName(), employeeId, year);
    }

    @PostMapping
    public ResponseEntity<LeaveResponse> create(Authentication auth, @Valid @RequestBody LeaveCreateRequest request) {
        LeaveResponse created = leaveService.create(auth.getName(), request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                        .path("/{id}").buildAndExpand(created.id()).toUri())
                .body(created);
    }

    @PostMapping("/{id}/approve")
    public LeaveResponse approve(Authentication auth, @PathVariable Long id,
                                 @Valid @RequestBody(required = false) LeaveDecisionRequest decision) {
        return leaveService.approve(auth.getName(), id, decision != null ? decision.comment() : null);
    }

    @PostMapping("/{id}/reject")
    public LeaveResponse reject(Authentication auth, @PathVariable Long id,
                                @Valid @RequestBody(required = false) LeaveDecisionRequest decision) {
        return leaveService.reject(auth.getName(), id, decision != null ? decision.comment() : null);
    }

    @PostMapping("/{id}/cancel")
    public LeaveResponse cancel(Authentication auth, @PathVariable Long id) {
        return leaveService.cancel(auth.getName(), id);
    }
}
