package com.portail.employes.repository;

import com.portail.employes.model.LeaveRequest;
import com.portail.employes.model.LeaveStatus;
import com.portail.employes.model.LeaveType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    @EntityGraph(attributePaths = {"employee", "employee.department"})
    @Query("""
            select l from LeaveRequest l
            where (:employeeId is null or l.employee.id = :employeeId)
              and (:status is null or l.status = :status)
            """)
    Page<LeaveRequest> search(@Param("employeeId") Long employeeId,
                              @Param("status") LeaveStatus status,
                              Pageable pageable);

    @Query("""
            select count(l) > 0 from LeaveRequest l
            where l.employee.id = :employeeId
              and l.status in :statuses
              and l.startDate <= :end and l.endDate >= :start
            """)
    boolean existsOverlap(@Param("employeeId") Long employeeId,
                          @Param("statuses") Collection<LeaveStatus> statuses,
                          @Param("start") LocalDate start,
                          @Param("end") LocalDate end);

    @Query("""
            select coalesce(sum(l.workingDays), 0) from LeaveRequest l
            where l.employee.id = :employeeId and l.type = :type and l.status = :status
              and l.startDate between :from and :to
            """)
    long sumWorkingDays(@Param("employeeId") Long employeeId,
                        @Param("type") LeaveType type,
                        @Param("status") LeaveStatus status,
                        @Param("from") LocalDate from,
                        @Param("to") LocalDate to);

    long countByStatus(LeaveStatus status);

    @EntityGraph(attributePaths = {"employee", "employee.department"})
    @Query("""
            select l from LeaveRequest l
            where l.status in :statuses
              and l.startDate <= :to and l.endDate >= :from
              and (:departmentId is null or l.employee.department.id = :departmentId)
            order by l.employee.lastName, l.employee.firstName, l.startDate
            """)
    List<LeaveRequest> findOverlapping(@Param("from") LocalDate from,
                                       @Param("to") LocalDate to,
                                       @Param("statuses") Collection<LeaveStatus> statuses,
                                       @Param("departmentId") Long departmentId);

    @Query("""
            select count(distinct l.employee.id) from LeaveRequest l
            where l.status = com.portail.employes.model.LeaveStatus.APPROVED
              and l.startDate <= :day and l.endDate >= :day
            """)
    long countEmployeesOnLeave(@Param("day") LocalDate day);

    @Modifying
    @Query("delete from LeaveRequest l where l.employee.id = :employeeId")
    void deleteByEmployeeId(@Param("employeeId") Long employeeId);
}
