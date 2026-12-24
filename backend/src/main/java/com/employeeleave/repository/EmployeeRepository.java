package com.employeeleave.repository;

import com.employeeleave.entity.Employee;
import com.employeeleave.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByUserId(Long userId);
    Optional<Employee> findByUserEmailIgnoreCase(String email);
    Optional<Employee> findByEmployeeCodeIgnoreCase(String employeeCode);
    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);
    long countByActiveTrue();
    List<Employee> findByManagerIdAndActiveTrueOrderByFullNameAsc(Long managerId);
    List<Employee> findByDepartmentIdAndActiveTrueOrderByFullNameAsc(Long departmentId);
    List<Employee> findByUserRoleInAndActiveTrueOrderByFullNameAsc(List<Role> roles);

    @Query("""
            SELECT e FROM Employee e
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(e.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.user.email) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:departmentId IS NULL OR e.department.id = :departmentId)
              AND (:active IS NULL OR e.active = :active)
            ORDER BY e.fullName ASC
            """)
    List<Employee> searchEmployees(
            @Param("search") String search,
            @Param("departmentId") Long departmentId,
            @Param("active") Boolean active
    );
}
