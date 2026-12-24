package com.employeeleave.controller;

import com.employeeleave.dto.Dtos.LeaveBalanceDto;
import com.employeeleave.entity.Employee;
import com.employeeleave.entity.Role;
import com.employeeleave.exception.ForbiddenException;
import com.employeeleave.exception.ResourceNotFoundException;
import com.employeeleave.repository.EmployeeRepository;
import com.employeeleave.service.AuthService;
import com.employeeleave.service.LeaveBalanceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/leave-balances")
public class LeaveBalanceController {

    private final LeaveBalanceService leaveBalanceService;
    private final AuthService authService;
    private final EmployeeRepository employeeRepository;

    public LeaveBalanceController(
            LeaveBalanceService leaveBalanceService,
            AuthService authService,
            EmployeeRepository employeeRepository) {
        this.leaveBalanceService = leaveBalanceService;
        this.authService = authService;
        this.employeeRepository = employeeRepository;
    }

    @GetMapping("/my")
    public ResponseEntity<List<LeaveBalanceDto>> getMyBalances(
            @RequestParam(required = false) Integer year) {
        Employee current = authService.getCurrentEmployee();
        int targetYear = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(leaveBalanceService.getBalancesForEmployee(current, targetYear));
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<LeaveBalanceDto>> getEmployeeBalances(
            @PathVariable Long employeeId,
            @RequestParam(required = false) Integer year) {
        Employee current = authService.getCurrentEmployee();
        Employee target = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));

        Role role = current.getUser().getRole();
        boolean isSelf = current.getId().equals(target.getId());
        boolean isManagerOfTarget = target.getManager() != null
                && target.getManager().getId().equals(current.getId());

        if (role != Role.ADMIN && !isSelf && !(role == Role.MANAGER && isManagerOfTarget)) {
            throw new ForbiddenException("You do not have permission to view this employee's balances.");
        }
        int targetYear = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(leaveBalanceService.getBalancesForEmployee(target, targetYear));
    }
}
