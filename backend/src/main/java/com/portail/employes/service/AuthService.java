package com.portail.employes.service;

import com.portail.employes.dto.LoginRequest;
import com.portail.employes.dto.LoginResponse;
import com.portail.employes.dto.PasswordChangeRequest;
import com.portail.employes.dto.UserInfo;
import com.portail.employes.exception.BusinessRuleException;
import com.portail.employes.model.AppUser;
import com.portail.employes.model.AuditAction;
import com.portail.employes.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class AuthService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final AuditService auditService;
    private final Clock clock;
    private final Duration validity;

    public AuthService(AppUserRepository userRepository, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                       AuditService auditService, Clock clock,
                       @Value("${app.jwt.validity-hours:8}") long validityHours) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.auditService = auditService;
        this.clock = clock;
        this.validity = Duration.ofHours(validityHours);
    }

    public LoginResponse login(LoginRequest request) {
        String attempted = request.username().trim();
        AppUser user = userRepository.findByUsernameIgnoreCase(attempted)
                .filter(AppUser::isEnabled)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElse(null);
        if (user == null) {
            String actor = attempted.length() > 60 ? attempted.substring(0, 60) : attempted;
            auditService.recordIndependently(actor.toLowerCase(), AuditAction.LOGIN_FAILED, "AppUser", null,
                    "Échec de connexion");
            throw new BadCredentialsException("Identifiant ou mot de passe incorrect");
        }
        auditService.record(user.getUsername(), AuditAction.LOGIN, "AppUser", user.getId(), null);

        Instant now = clock.instant();
        Instant expiresAt = now.plus(validity);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("portail-employes")
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("roles", List.of(user.getRole().name()))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new LoginResponse(token, expiresAt, UserInfo.from(user));
    }

    @Transactional(readOnly = true)
    public UserInfo me(String username) {
        return UserInfo.from(getUser(username));
    }

    public void changePassword(String username, PasswordChangeRequest request) {
        AppUser user = getUser(username);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("Le mot de passe actuel est incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        auditService.record(user.getUsername(), AuditAction.PASSWORD_CHANGE, "AppUser", user.getId(), null);
    }

    private AppUser getUser(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new AccessDeniedException("Compte introuvable"));
    }
}
