package com.portail.employes.repository;

import com.portail.employes.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.portail.employes.model.Role;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsernameIgnoreCase(String username);

    Optional<AppUser> findByEmployeeId(Long employeeId);

    boolean existsByUsernameIgnoreCase(String username);

    List<AppUser> findByRoleAndEnabledTrue(Role role);

    boolean existsByEmployeeId(Long employeeId);

    @Modifying
    @Query("delete from AppUser u where u.employee.id = :employeeId")
    void deleteByEmployeeId(@Param("employeeId") Long employeeId);
}
