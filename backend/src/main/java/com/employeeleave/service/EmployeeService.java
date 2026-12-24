package com.employeeleave.service;

import com.employeeleave.dto.Dtos.EmployeeCreateRequest;
import com.employeeleave.dto.Dtos.EmployeeDto;
import com.employeeleave.dto.Dtos.EmployeeUpdateRequest;
import com.employeeleave.entity.Department;
import com.employeeleave.entity.Employee;
import com.employeeleave.entity.Role;
import com.employeeleave.entity.User;
import com.employeeleave.exception.BadRequestException;
import com.employeeleave.exception.ForbiddenException;
import com.employeeleave.exception.ResourceNotFoundException;
import com.employeeleave.repository.DepartmentRepository;
import com.employeeleave.repository.EmployeeRepository;
import com.employeeleave.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveBalanceService leaveBalanceService;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            LeaveBalanceService leaveBalanceService,
            AuthService authService,
            PasswordEncoder passwordEncoder) {
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.leaveBalanceService = leaveBalanceService;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto> search(String search, Long departmentId, Boolean active) {
        return employeeRepository.searchEmployees(trimToNull(search), departmentId, active)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto> getPotentialManagers() {
        return employeeRepository.findByUserRoleInAndActiveTrueOrderByFullNameAsc(
                        List.of(Role.MANAGER, Role.ADMIN))
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto> getMyTeam() {
        Employee current = authService.getCurrentEmployee();
        if (current.getUser().getRole() == Role.ADMIN) {
            return search(null, null, true);
        }
        return employeeRepository.findByManagerIdAndActiveTrueOrderByFullNameAsc(current.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmployeeDto getById(Long id) {
        Employee current = authService.getCurrentEmployee();
        Employee target = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));

        Role role = current.getUser().getRole();
        boolean isSelf = current.getId().equals(target.getId());
        boolean isDirectManager = target.getManager() != null && target.getManager().getId().equals(current.getId());

        if (role != Role.ADMIN && !isSelf && !(role == Role.MANAGER && isDirectManager)) {
            throw new ForbiddenException("You do not have permission to view this employee.");
        }
        return toDto(target);
    }

    @Transactional
    public EmployeeDto create(EmployeeCreateRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BadRequestException("An account with this email already exists.");
        }
        Role role = parseRole(request.role());

        String code = trimToNull(request.employeeCode());
        if (code == null) {
            code = authService.generateNextEmployeeCode();
        } else if (employeeRepository.existsByEmployeeCodeIgnoreCase(code)) {
            throw new BadRequestException("Employee code already exists: " + code);
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setEnabled(true);
        user = userRepository.save(user);

        Employee employee = new Employee();
        employee.setUser(user);
        employee.setEmployeeCode(code.toUpperCase());
        employee.setFullName(request.fullName().trim());
        employee.setPhone(trimToNull(request.phone()));
        employee.setJobTitle(trimToNull(request.jobTitle()));
        employee.setJoiningDate(request.joiningDate() != null ? request.joiningDate() : LocalDate.now());
        employee.setActive(true);

        if (request.departmentId() != null) {
            Department dept = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new BadRequestException("Selected department does not exist."));
            employee.setDepartment(dept);
        }
        if (request.managerId() != null) {
            Employee manager = employeeRepository.findById(request.managerId())
                    .orElseThrow(() -> new BadRequestException("Selected manager does not exist."));
            employee.setManager(manager);
        }

        employee = employeeRepository.save(employee);
        leaveBalanceService.initializeBalancesForEmployee(employee, LocalDate.now().getYear());
        return toDto(employee);
    }

    @Transactional
    public EmployeeDto update(Long id, EmployeeUpdateRequest request) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));

        Role role = parseRole(request.role());
        employee.getUser().setRole(role);
        employee.setFullName(request.fullName().trim());
        employee.setPhone(trimToNull(request.phone()));
        employee.setJobTitle(trimToNull(request.jobTitle()));
        if (request.joiningDate() != null) {
            employee.setJoiningDate(request.joiningDate());
        }

        if (request.departmentId() != null) {
            Department dept = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new BadRequestException("Selected department does not exist."));
            employee.setDepartment(dept);
        } else {
            employee.setDepartment(null);
        }

        if (request.managerId() != null) {
            if (request.managerId().equals(id)) {
                throw new BadRequestException("An employee cannot be assigned as their own manager.");
            }
            Employee manager = employeeRepository.findById(request.managerId())
                    .orElseThrow(() -> new BadRequestException("Selected manager does not exist."));
            employee.setManager(manager);
        } else {
            employee.setManager(null);
        }

        if (request.active() != null) {
            employee.setActive(request.active());
            employee.getUser().setEnabled(request.active());
        }

        userRepository.save(employee.getUser());
        return toDto(employeeRepository.save(employee));
    }

    @Transactional
    public void deactivate(Long id) {
        Employee current = authService.getCurrentEmployee();
        if (current.getId().equals(id)) {
            throw new BadRequestException("You cannot deactivate your own account.");
        }
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        employee.setActive(false);
        employee.getUser().setEnabled(false);
        userRepository.save(employee.getUser());
        employeeRepository.save(employee);
    }

    private Role parseRole(String raw) {
        try {
            return Role.valueOf(raw.trim().toUpperCase());
        } catch (Exception ex) {
            throw new BadRequestException("Role must be EMPLOYEE, MANAGER, or ADMIN.");
        }
    }

    private String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    public EmployeeDto toDto(Employee e) {
        return new EmployeeDto(
                e.getId(),
                e.getUser().getId(),
                e.getEmployeeCode(),
                e.getFullName(),
                e.getUser().getEmail(),
                e.getUser().getRole().name(),
                e.getPhone(),
                e.getJobTitle(),
                e.getDepartment() != null ? e.getDepartment().getId() : null,
                e.getDepartment() != null ? e.getDepartment().getName() : null,
                e.getManager() != null ? e.getManager().getId() : null,
                e.getManager() != null ? e.getManager().getFullName() : null,
                e.getJoiningDate(),
                e.isActive()
        );
    }
}
