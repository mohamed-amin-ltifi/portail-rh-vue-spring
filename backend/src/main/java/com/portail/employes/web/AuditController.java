package com.portail.employes.web;

import com.portail.employes.dto.AuditEntryResponse;
import com.portail.employes.dto.PageResponse;
import com.portail.employes.model.AuditAction;
import com.portail.employes.service.AuditService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit")
@Tag(name = "Journal d'audit", description = "Historique des actions sensibles (RH uniquement)")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public PageResponse<AuditEntryResponse> search(
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) AuditAction action,
            @PageableDefault(size = 20, sort = {"timestamp", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return auditService.search(actor, entityType, action, pageable);
    }
}
