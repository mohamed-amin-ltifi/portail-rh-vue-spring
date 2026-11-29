package com.portail.employes.service;

import com.portail.employes.dto.LeaveBalance;
import com.portail.employes.dto.LeaveCreateRequest;
import com.portail.employes.dto.LeaveResponse;
import com.portail.employes.dto.PageResponse;
import com.portail.employes.exception.BusinessRuleException;
import com.portail.employes.exception.ConflictException;
import com.portail.employes.exception.ResourceNotFoundException;
import com.portail.employes.model.*;
import com.portail.employes.repository.AppUserRepository;
import com.portail.employes.repository.EmployeeRepository;
import com.portail.employes.repository.LeaveRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Leave workflow: an employee files a request (PENDING), an administrator approves or rejects it,
 * and the requester (or an administrator) may cancel it while it has not started.
 */
@Service
@Transactional
public class LeaveService {

    private final LeaveRequestRepository leaveRepository;
    private final EmployeeRepository employeeRepository;
    private final AppUserRepository userRepository;
    private final Clock clock;
    private final int annualPaidDays;

    public LeaveService(LeaveRequestRepository leaveRepository, EmployeeRepository employeeRepository,
                        AppUserRepository userRepository, Clock clock,
                        @Value("${app.leave.annual-paid-days:25}") int annualPaidDays) {
        this.leaveRepository = leaveRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.clock = clock;
        this.annualPaidDays = annualPaidDays;
    }

    @Transactional(readOnly = true)
    public PageResponse<LeaveResponse> search(String username, Long employeeId, LeaveStatus status, Pageable pageable) {
        AppUser actor = actor(username);
        Long scope = actor.isAdmin() ? employeeId : ownEmployeeId(actor);
        return PageResponse.from(leaveRepository.search(scope, status, pageable).map(LeaveResponse::from));
    }

    @Transactional(readOnly = true)
    public LeaveBalance balance(String username, Long employeeId, Integer year) {
        AppUser actor = actor(username);
        Long target = actor.isAdmin() && employeeId != null ? employeeId : ownEmployeeId(actor);
        if (!employeeRepository.existsById(target)) {
            throw new ResourceNotFoundException("Employé introuvable : " + target);
        }
        return computeBalance(target, year != null ? year : LocalDate.now(clock).getYear());
    }

    public LeaveResponse create(String username, LeaveCreateRequest request) {
        AppUser actor = actor(username);
        Long employeeId = actor.isAdmin() && request.employeeId() != null ? request.employeeId() : ownEmployeeId(actor);
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employé introuvable : " + employeeId));

        LocalDate start = request.startDate();
        LocalDate end = request.endDate();
        if (end.isBefore(start)) {
            throw new BusinessRuleException("La date de fin doit être postérieure ou égale à la date de début");
        }
        if (start.getYear() != end.getYear()) {
            throw new BusinessRuleException("Une demande doit rester dans la même année civile : faites-en deux");
        }
        if (!actor.isAdmin() && request.type() != LeaveType.SICK && start.isBefore(LocalDate.now(clock))) {
            throw new BusinessRuleException("La date de début ne peut pas être dans le passé");
        }
        int days = WorkingDays.between(start, end);
        if (days == 0) {
            throw new BusinessRuleException("La période choisie ne contient aucun jour ouvré");
        }
        if (leaveRepository.existsOverlap(employeeId, LeaveStatus.ACTIVE, start, end)) {
            throw new ConflictException("Une demande en cours ou validée existe déjà sur cette période");
        }
        if (request.type() == LeaveType.PAID_LEAVE) {
            LeaveBalance balance = computeBalance(employeeId, start.getYear());
            if (days > balance.remaining()) {
                throw new ConflictException("Solde de congés payés insuffisant : " + balance.remaining()
                        + " jour(s) disponible(s), " + days + " demandé(s)");
            }
        }

        LeaveRequest leave = new LeaveRequest();
        leave.setEmployee(employee);
        leave.setType(request.type());
        leave.setStartDate(start);
        leave.setEndDate(end);
        leave.setWorkingDays(days);
        leave.setReason(StringUtils.hasText(request.reason()) ? request.reason().trim() : null);
        leave.setStatus(LeaveStatus.PENDING);
        leave.setCreatedAt(LocalDateTime.now(clock));
        return LeaveResponse.from(leaveRepository.save(leave));
    }

    public LeaveResponse approve(String username, Long id, String comment) {
        return decide(username, id, comment, LeaveStatus.APPROVED);
    }

    public LeaveResponse reject(String username, Long id, String comment) {
        return decide(username, id, comment, LeaveStatus.REJECTED);
    }

    public LeaveResponse cancel(String username, Long id) {
        AppUser actor = actor(username);
        LeaveRequest leave = getEntity(id);
        boolean owner = actor.getEmployee() != null && actor.getEmployee().getId().equals(leave.getEmployee().getId());
        if (!actor.isAdmin() && !owner) {
            throw new AccessDeniedException("Vous ne pouvez annuler que vos propres demandes");
        }
        boolean cancellable = leave.getStatus() == LeaveStatus.PENDING
                || (leave.getStatus() == LeaveStatus.APPROVED && leave.getStartDate().isAfter(LocalDate.now(clock)));
        if (!cancellable) {
            throw new ConflictException("Cette demande ne peut plus être annulée");
        }
        leave.setStatus(LeaveStatus.CANCELLED);
        leave.setDecidedBy(actor.getUsername());
        leave.setDecidedAt(LocalDateTime.now(clock));
        return LeaveResponse.from(leave);
    }

    private LeaveResponse decide(String username, Long id, String comment, LeaveStatus decision) {
        AppUser actor = actor(username);
        if (!actor.isAdmin()) {
            throw new AccessDeniedException("Seuls les administrateurs peuvent valider ou refuser une demande");
        }
        LeaveRequest leave = getEntity(id);
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ConflictException("Cette demande a déjà été traitée");
        }
        leave.setStatus(decision);
        leave.setDecisionComment(StringUtils.hasText(comment) ? comment.trim() : null);
        leave.setDecidedBy(actor.getUsername());
        leave.setDecidedAt(LocalDateTime.now(clock));
        return LeaveResponse.from(leave);
    }

    private LeaveBalance computeBalance(Long employeeId, int year) {
        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate to = LocalDate.of(year, 12, 31);
        long taken = leaveRepository.sumWorkingDays(employeeId, LeaveType.PAID_LEAVE, LeaveStatus.APPROVED, from, to);
        long pending = leaveRepository.sumWorkingDays(employeeId, LeaveType.PAID_LEAVE, LeaveStatus.PENDING, from, to);
        return new LeaveBalance(employeeId, year, annualPaidDays, taken, pending, annualPaidDays - taken - pending);
    }

    private LeaveRequest getEntity(Long id) {
        return leaveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande de congé introuvable : " + id));
    }

    private AppUser actor(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new AccessDeniedException("Compte introuvable"));
    }

    private static Long ownEmployeeId(AppUser actor) {
        if (actor.getEmployee() == null) {
            throw new AccessDeniedException("Aucune fiche employé n'est associée à ce compte");
        }
        return actor.getEmployee().getId();
    }
}
