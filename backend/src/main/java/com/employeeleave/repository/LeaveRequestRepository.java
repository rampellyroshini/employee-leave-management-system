package com.employeeleave.repository;

import com.employeeleave.entity.LeaveRequest;
import com.employeeleave.entity.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    List<LeaveRequest> findByEmployeeIdAndStatusOrderByCreatedAtDesc(Long employeeId, LeaveStatus status);

    long countByStatus(LeaveStatus status);

    long countByEmployeeIdAndStatus(Long employeeId, LeaveStatus status);

    @Query("""
            SELECT COUNT(lr) > 0 FROM LeaveRequest lr
            WHERE lr.employee.id = :employeeId
              AND lr.status IN :statuses
              AND lr.fromDate <= :toDate
              AND lr.toDate >= :fromDate
            """)
    boolean existsOverlappingRequest(
            @Param("employeeId") Long employeeId,
            @Param("statuses") List<LeaveStatus> statuses,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("""
            SELECT lr FROM LeaveRequest lr
            WHERE lr.status = :status
              AND lr.employee.manager.id = :managerId
            ORDER BY lr.createdAt ASC
            """)
    List<LeaveRequest> findByManagerAndStatus(
            @Param("managerId") Long managerId,
            @Param("status") LeaveStatus status
    );

    @Query("""
            SELECT lr FROM LeaveRequest lr
            WHERE (:status IS NULL OR lr.status = :status)
              AND (:leaveTypeId IS NULL OR lr.leaveType.id = :leaveTypeId)
              AND (:departmentId IS NULL OR lr.employee.department.id = :departmentId)
              AND (:managerId IS NULL OR lr.employee.manager.id = :managerId)
              AND (:fromDate IS NULL OR lr.toDate >= :fromDate)
              AND (:toDate IS NULL OR lr.fromDate <= :toDate)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(lr.employee.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(lr.employee.employeeCode) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY lr.createdAt DESC
            """)
    List<LeaveRequest> searchRequests(
            @Param("status") LeaveStatus status,
            @Param("leaveTypeId") Long leaveTypeId,
            @Param("departmentId") Long departmentId,
            @Param("managerId") Long managerId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("search") String search
    );

    @Query("""
            SELECT lr FROM LeaveRequest lr
            WHERE lr.status = com.employeeleave.entity.LeaveStatus.APPROVED
              AND lr.fromDate <= :endDate
              AND lr.toDate >= :startDate
              AND (:departmentId IS NULL OR lr.employee.department.id = :departmentId)
            ORDER BY lr.fromDate ASC
            """)
    List<LeaveRequest> findApprovedBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("departmentId") Long departmentId
    );
}
