package com.portail.employes.dto;

import com.portail.employes.model.AppUser;
import com.portail.employes.model.Role;

public record AccountResponse(Long id, String username, Role role, boolean enabled) {

    public static AccountResponse from(AppUser user) {
        return new AccountResponse(user.getId(), user.getUsername(), user.getRole(), user.isEnabled());
    }
}
