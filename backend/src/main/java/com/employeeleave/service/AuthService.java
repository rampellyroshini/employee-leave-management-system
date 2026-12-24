package com.employeeleave.service;

import com.employeeleave.dto.Dtos.*;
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
import com.employeeleave.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveBalanceService leaveBalanceService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final boolean allowSelfRegistration;

    public AuthService(
            UserRepository userRepository,
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository,
            LeaveBalanceService leaveBalanceService,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            @Value("${app.allow-self-registration:true}") boolean allowSelfRegistration) {
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.leaveBalanceService = leaveBalanceService;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.allowSelfRegistration = allowSelfRegistration;
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        Employee employee = employeeRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee profile not found."));

        if (!employee.isActive() || !user.isEnabled()) {
            throw new ForbiddenException("Your account is deactivated. Please contact Admin.");
        }

        String token = jwtService.generateToken(user.getEmail(), user.getRole().name(), user.getId());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), toProfileDto(employee));
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!allowSelfRegistration) {
            throw new ForbiddenException("Self-registration is disabled. Please ask an Admin to create your account.");
        }
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BadRequestException("An account with this email already exists.");
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.EMPLOYEE);
        user.setEnabled(true);
        user = userRepository.save(user);

        Department department = null;
        if (request.departmentId() != null) {
            department = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new BadRequestException("Selected department does not exist."));
        }

        Employee employee = new Employee();
        employee.setUser(user);
        employee.setEmployeeCode(generateNextEmployeeCode());
        employee.setFullName(request.fullName().trim());
        employee.setPhone(trimToNull(request.phone()));
        employee.setJobTitle(trimToNull(request.jobTitle()) != null ? request.jobTitle().trim() : "Employee");
        employee.setDepartment(department);
        if (department != null && department.getManager() != null) {
            employee.setManager(department.getManager());
        }
        employee.setJoiningDate(LocalDate.now());
        employee.setActive(true);
        employee = employeeRepository.save(employee);

        leaveBalanceService.initializeBalancesForEmployee(employee, LocalDate.now().getYear());

        String token = jwtService.generateToken(user.getEmail(), user.getRole().name(), user.getId());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), toProfileDto(employee));
    }

    @Transactional(readOnly = true)
    public Employee getCurrentEmployee() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new ForbiddenException("Authentication required.");
        }
        return employeeRepository.findByUserEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Employee profile not found for current user."));
    }

    @Transactional(readOnly = true)
    public UserProfileDto getCurrentProfile() {
        return toProfileDto(getCurrentEmployee());
    }

    @Transactional
    public UserProfileDto updateCurrentProfile(ProfileUpdateRequest request) {
        Employee employee = getCurrentEmployee();
        employee.setFullName(request.fullName().trim());
        employee.setPhone(trimToNull(request.phone()));
        if (trimToNull(request.jobTitle()) != null) {
            employee.setJobTitle(request.jobTitle().trim());
        }
        return toProfileDto(employeeRepository.save(employee));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        Employee employee = getCurrentEmployee();
        User user = employee.getUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    public String generateNextEmployeeCode() {
        long next = employeeRepository.count() + 1;
        String code;
        do {
            code = String.format("EMP-%03d", next);
            next++;
        } while (employeeRepository.existsByEmployeeCodeIgnoreCase(code));
        return code;
    }

    public static UserProfileDto toProfileDto(Employee e) {
        return new UserProfileDto(
                e.getUser().getId(),
                e.getId(),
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

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
