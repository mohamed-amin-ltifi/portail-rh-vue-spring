package com.portail.employes.web;

import com.portail.employes.dto.AnnouncementRequest;
import com.portail.employes.dto.AnnouncementResponse;
import com.portail.employes.dto.PageResponse;
import com.portail.employes.model.AnnouncementCategory;
import com.portail.employes.service.AnnouncementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/announcements")
@Tag(name = "Annonces", description = "Actualités de l'entreprise (lecture : tous, écriture : RH)")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    @Operation(summary = "Fil d'annonces : épinglées d'abord, puis les plus récentes")
    public PageResponse<AnnouncementResponse> feed(@RequestParam(required = false) AnnouncementCategory category,
                                                   @PageableDefault(size = 10) Pageable pageable) {
        return announcementService.feed(category, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnnouncementResponse create(Authentication auth, @Valid @RequestBody AnnouncementRequest request) {
        return announcementService.create(auth.getName(), request);
    }

    @PutMapping("/{id}")
    public AnnouncementResponse update(Authentication auth, @PathVariable Long id, @Valid @RequestBody AnnouncementRequest request) {
        return announcementService.update(auth.getName(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication auth, @PathVariable Long id) {
        announcementService.delete(auth.getName(), id);
    }
}
