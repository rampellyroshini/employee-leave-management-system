package com.employeeleave.service;

import com.employeeleave.dto.Dtos.LeaveTypeDto;
import com.employeeleave.dto.Dtos.LeaveTypeRequest;
import com.employeeleave.entity.Employee;
import com.employeeleave.entity.LeaveType;
import com.employeeleave.exception.BadRequestException;
import com.employeeleave.exception.ResourceNotFoundException;
import com.employeeleave.repository.EmployeeRepository;
import com.employeeleave.repository.LeaveTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class LeaveTypeService {

    private final LeaveTypeRepository leaveTypeRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceService leaveBalanceService;

    public LeaveTypeService(
            LeaveTypeRepository leaveTypeRepository,
            EmployeeRepository employeeRepository,
            LeaveBalanceService leaveBalanceService) {
        this.leaveTypeRepository = leaveTypeRepository;
        this.employeeRepository = employeeRepository;
        this.leaveBalanceService = leaveBalanceService;
    }

    @Transactional(readOnly = true)
    public List<LeaveTypeDto> getAll(boolean activeOnly) {
        List<LeaveType> list = activeOnly
                ? leaveTypeRepository.findByActiveTrueOrderByCodeAsc()
                : leaveTypeRepository.findAllByOrderByCodeAsc();
        return list.stream().map(this::toDto).toList();
    }

    @Transactional
    public LeaveTypeDto create(LeaveTypeRequest request) {
        String code = request.code().trim().toUpperCase();
        String name = request.name().trim();
        if (leaveTypeRepository.existsByCodeIgnoreCase(code)) {
            throw new BadRequestException("Leave type code already exists: " + code);
        }
        if (leaveTypeRepository.existsByNameIgnoreCase(name)) {
            throw new BadRequestException("Leave type name already exists: " + name);
        }

        LeaveType lt = new LeaveType();
        lt.setCode(code);
        lt.setName(name);
        lt.setDescription(request.description() != null ? request.description().trim() : null);
        lt.setAnnualEntitlement(request.paid() ? request.annualEntitlement() : 0);
        lt.setPaid(request.paid());
        lt.setActive(request.active() == null || request.active());
        lt = leaveTypeRepository.save(lt);

        // Initialize current-year balances for existing employees
        int currentYear = LocalDate.now().getYear();
        for (Employee emp : employeeRepository.findAll()) {
            leaveBalanceService.getOrCreateBalance(emp, lt, currentYear);
        }

        return toDto(lt);
    }

    @Transactional
    public LeaveTypeDto update(Long id, LeaveTypeRequest request) {
        LeaveType lt = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found."));
        String code = request.code().trim().toUpperCase();
        leaveTypeRepository.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BadRequestException("Another leave type already uses code: " + code);
            }
        });

        lt.setCode(code);
        lt.setName(request.name().trim());
        lt.setDescription(request.description() != null ? request.description().trim() : null);
        lt.setPaid(request.paid());
        lt.setAnnualEntitlement(request.paid() ? request.annualEntitlement() : 0);
        if (request.active() != null) {
            lt.setActive(request.active());
        }
        return toDto(leaveTypeRepository.save(lt));
    }

    private LeaveTypeDto toDto(LeaveType lt) {
        return new LeaveTypeDto(
                lt.getId(),
                lt.getCode(),
                lt.getName(),
                lt.getDescription(),
                lt.getAnnualEntitlement(),
                lt.isPaid(),
                lt.isActive()
        );
    }
}
