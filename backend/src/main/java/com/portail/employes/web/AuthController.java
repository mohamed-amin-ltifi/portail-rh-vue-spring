package com.portail.employes.web;

import com.portail.employes.dto.LoginRequest;
import com.portail.employes.dto.LoginResponse;
import com.portail.employes.dto.PasswordChangeRequest;
import com.portail.employes.dto.UserInfo;
import com.portail.employes.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserInfo me(Authentication authentication) {
        return authService.me(authentication.getName());
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(Authentication authentication, @Valid @RequestBody PasswordChangeRequest request) {
        authService.changePassword(authentication.getName(), request);
    }
}
