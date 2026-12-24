package com.employeeleave.service;

import com.employeeleave.dto.Dtos.LeaveBalanceDto;
import com.employeeleave.entity.Employee;
import com.employeeleave.entity.LeaveBalance;
import com.employeeleave.entity.LeaveType;
import com.employeeleave.repository.LeaveBalanceRepository;
import com.employeeleave.repository.LeaveTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class LeaveBalanceService {

    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveTypeRepository leaveTypeRepository;

    public LeaveBalanceService(
            LeaveBalanceRepository leaveBalanceRepository,
            LeaveTypeRepository leaveTypeRepository) {
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveTypeRepository = leaveTypeRepository;
    }

    @Transactional
    public void initializeBalancesForEmployee(Employee employee, int year) {
        List<LeaveType> leaveTypes = leaveTypeRepository.findByActiveTrueOrderByCodeAsc();
        for (LeaveType lt : leaveTypes) {
            getOrCreateBalance(employee, lt, year);
        }
    }

    @Transactional
    public LeaveBalance getOrCreateBalance(Employee employee, LeaveType leaveType, int year) {
        return leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndLeaveYear(employee.getId(), leaveType.getId(), year)
                .orElseGet(() -> {
                    LeaveBalance lb = new LeaveBalance();
                    lb.setEmployee(employee);
                    lb.setLeaveType(leaveType);
                    lb.setLeaveYear(year);
                    lb.setEntitledDays(leaveType.isPaid()
                            ? BigDecimal.valueOf(leaveType.getAnnualEntitlement())
                            : BigDecimal.ZERO);
                    lb.setUsedDays(BigDecimal.ZERO);
                    lb.setPendingDays(BigDecimal.ZERO);
                    return leaveBalanceRepository.save(lb);
                });
    }

    @Transactional
    public List<LeaveBalanceDto> getBalancesForEmployee(Employee employee, int year) {
        initializeBalancesForEmployee(employee, year);
        return leaveBalanceRepository
                .findByEmployeeIdAndLeaveYearOrderByLeaveTypeCodeAsc(employee.getId(), year)
                .stream()
                .map(this::toDto)
                .toList();
    }

    public LeaveBalanceDto toDto(LeaveBalance lb) {
        BigDecimal available = lb.getLeaveType().isPaid()
                ? lb.getAvailableDays()
                : BigDecimal.ZERO;
        return new LeaveBalanceDto(
                lb.getId(),
                lb.getEmployee().getId(),
                lb.getEmployee().getFullName(),
                lb.getLeaveType().getId(),
                lb.getLeaveType().getCode(),
                lb.getLeaveType().getName(),
                lb.getLeaveType().isPaid(),
                lb.getLeaveYear(),
                lb.getEntitledDays(),
                lb.getUsedDays(),
                lb.getPendingDays(),
                available
        );
    }
}
