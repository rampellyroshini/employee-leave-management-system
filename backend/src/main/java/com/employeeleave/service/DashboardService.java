package com.employeeleave.service;

import com.employeeleave.dto.Dtos.DashboardSummaryDto;
import com.employeeleave.dto.Dtos.LeaveBalanceDto;
import com.employeeleave.dto.Dtos.LeaveRequestDto;
import com.employeeleave.entity.Employee;
import com.employeeleave.entity.LeaveStatus;
import com.employeeleave.entity.Role;
import com.employeeleave.repository.DepartmentRepository;
import com.employeeleave.repository.EmployeeRepository;
import com.employeeleave.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class DashboardService {

    private final AuthService authService;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceService leaveBalanceService;
    private final LeaveRequestService leaveRequestService;

    public DashboardService(
            AuthService authService,
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository,
            LeaveRequestRepository leaveRequestRepository,
            LeaveBalanceService leaveBalanceService,
            LeaveRequestService leaveRequestService) {
        this.authService = authService;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.leaveBalanceService = leaveBalanceService;
        this.leaveRequestService = leaveRequestService;
    }

    @Transactional
    public DashboardSummaryDto getSummary() {
        Employee current = authService.getCurrentEmployee();
        Role role = current.getUser().getRole();
        int currentYear = LocalDate.now().getYear();
        LocalDate today = LocalDate.now();

        List<LeaveBalanceDto> myBalances = leaveBalanceService.getBalancesForEmployee(current, currentYear);
        BigDecimal totalAvailablePaid = myBalances.stream()
                .filter(LeaveBalanceDto::paid)
                .map(LeaveBalanceDto::availableDays)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long onLeaveToday = leaveRequestRepository.findApprovedBetween(today, today, null).size();

        if (role == Role.ADMIN) {
            List<LeaveRequestDto> recent = leaveRequestRepository
                    .searchRequests(null, null, null, null, null, null, null)
                    .stream().limit(8).map(leaveRequestService::toDto).toList();
            return new DashboardSummaryDto(
                    role.name(),
                    employeeRepository.countByActiveTrue(),
                    departmentRepository.findByActiveTrueOrderByNameAsc().size(),
                    leaveRequestRepository.countByStatus(LeaveStatus.PENDING),
                    leaveRequestRepository.countByStatus(LeaveStatus.APPROVED),
                    leaveRequestRepository.countByStatus(LeaveStatus.REJECTED),
                    leaveRequestRepository.countByStatus(LeaveStatus.CANCELLED),
                    onLeaveToday,
                    totalAvailablePaid,
                    myBalances,
                    recent
            );
        }

        if (role == Role.MANAGER) {
            long teamCount = employeeRepository.findByManagerIdAndActiveTrueOrderByFullNameAsc(current.getId()).size();
            long pending = leaveRequestRepository.findByManagerAndStatus(current.getId(), LeaveStatus.PENDING).size();
            long approved = leaveRequestRepository.findByManagerAndStatus(current.getId(), LeaveStatus.APPROVED).size();
            long rejected = leaveRequestRepository.findByManagerAndStatus(current.getId(), LeaveStatus.REJECTED).size();
            long cancelled = leaveRequestRepository.findByManagerAndStatus(current.getId(), LeaveStatus.CANCELLED).size();
            List<LeaveRequestDto> recent = leaveRequestRepository
                    .searchRequests(null, null, null, current.getId(), null, null, null)
                    .stream().limit(8).map(leaveRequestService::toDto).toList();
            return new DashboardSummaryDto(
                    role.name(),
                    teamCount,
                    departmentRepository.findByActiveTrueOrderByNameAsc().size(),
                    pending, approved, rejected, cancelled,
                    onLeaveToday,
                    totalAvailablePaid,
                    myBalances,
                    recent
            );
        }

        // EMPLOYEE
        List<LeaveRequestDto> recent = leaveRequestRepository
                .findByEmployeeIdOrderByCreatedAtDesc(current.getId())
                .stream().limit(8).map(leaveRequestService::toDto).toList();
        return new DashboardSummaryDto(
                role.name(),
                1,
                departmentRepository.findByActiveTrueOrderByNameAsc().size(),
                leaveRequestRepository.countByEmployeeIdAndStatus(current.getId(), LeaveStatus.PENDING),
                leaveRequestRepository.countByEmployeeIdAndStatus(current.getId(), LeaveStatus.APPROVED),
                leaveRequestRepository.countByEmployeeIdAndStatus(current.getId(), LeaveStatus.REJECTED),
                leaveRequestRepository.countByEmployeeIdAndStatus(current.getId(), LeaveStatus.CANCELLED),
                onLeaveToday,
                totalAvailablePaid,
                myBalances,
                recent
        );
    }
}
