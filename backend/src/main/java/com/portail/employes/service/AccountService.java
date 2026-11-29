package com.portail.employes.service;

import com.portail.employes.dto.AccountRequest;
import com.portail.employes.dto.AccountResponse;
import com.portail.employes.exception.ConflictException;
import com.portail.employes.exception.ResourceNotFoundException;
import com.portail.employes.model.AppUser;
import com.portail.employes.model.Employee;
import com.portail.employes.model.Role;
import com.portail.employes.repository.AppUserRepository;
import com.portail.employes.repository.EmployeeRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** User accounts linked to employees (managed by administrators). */
@Service
@Transactional
public class AccountService {

    private final AppUserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountService(AppUserRepository userRepository, EmployeeRepository employeeRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AccountResponse findByEmployee(Long employeeId) {
        return userRepository.findByEmployeeId(employeeId).map(AccountResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun compte pour l'employé " + employeeId));
    }

    public AccountResponse create(Long employeeId, AccountRequest request) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employé introuvable : " + employeeId));
        if (userRepository.existsByEmployeeId(employeeId)) {
            throw new ConflictException("Cet employé possède déjà un compte");
        }
        String username = request.username().trim().toLowerCase();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("L'identifiant '" + username + "' est déjà utilisé");
        }
        Role role = request.role() != null ? request.role() : Role.EMPLOYEE;
        AppUser user = new AppUser(username, passwordEncoder.encode(request.password()), role, employee);
        return AccountResponse.from(userRepository.save(user));
    }
}
