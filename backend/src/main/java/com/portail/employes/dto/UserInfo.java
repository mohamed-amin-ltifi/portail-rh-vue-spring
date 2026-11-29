package com.portail.employes.dto;

import com.portail.employes.model.AppUser;
import com.portail.employes.model.Employee;
import com.portail.employes.model.Role;

public record UserInfo(String username, Role role, Long employeeId, String displayName) {

    public static UserInfo from(AppUser user) {
        Employee e = user.getEmployee();
        return new UserInfo(user.getUsername(), user.getRole(),
                e != null ? e.getId() : null,
                e != null ? e.getFirstName() + " " + e.getLastName() : user.getUsername());
    }
}
