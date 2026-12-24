package com.employeeleave.service;

import com.employeeleave.dto.Dtos.*;
import com.employeeleave.entity.*;
import com.employeeleave.exception.BadRequestException;
import com.employeeleave.exception.ForbiddenException;
import com.employeeleave.exception.ResourceNotFoundException;
import com.employeeleave.repository.LeaveBalanceRepository;
import com.employeeleave.repository.LeaveRequestRepository;
import com.employeeleave.repository.LeaveTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class LeaveRequestService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveBalanceService leaveBalanceService;
    private final HolidayService holidayService;
    private final AuthService authService;

    public LeaveRequestService(
            LeaveRequestRepository leaveRequestRepository,
            LeaveTypeRepository leaveTypeRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            LeaveBalanceService leaveBalanceService,
            HolidayService holidayService,
            AuthService authService) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveBalanceService = leaveBalanceService;
        this.holidayService = holidayService;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public WorkingDaysPreviewDto previewWorkingDays(LocalDate fromDate, LocalDate toDate) {
        validateDateRange(fromDate, toDate);
        Set<LocalDate> holidays = holidayService.getHolidayDatesBetween(fromDate, toDate);

        long calendarDays = ChronoUnit.DAYS.between(fromDate, toDate) + 1;
        long weekends = 0;
        long holidayHits = 0;
        long working = 0;

        LocalDate cursor = fromDate;
        while (!cursor.isAfter(toDate)) {
            DayOfWeek dow = cursor.getDayOfWeek();
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
                weekends++;
            } else if (holidays.contains(cursor)) {
                holidayHits++;
            } else {
                working++;
            }
            cursor = cursor.plusDays(1);
        }

        return new WorkingDaysPreviewDto(
                fromDate, toDate, BigDecimal.valueOf(working), calendarDays, weekends, holidayHits);
    }

    @Transactional
    public LeaveRequestDto apply(LeaveApplyRequest req) {
        Employee employee = authService.getCurrentEmployee();
        if (!employee.isActive()) {
            throw new ForbiddenException("Inactive employees cannot submit leave requests.");
        }

        validateDateRange(req.fromDate(), req.toDate());
        LeaveType leaveType = leaveTypeRepository.findById(req.leaveTypeId())
                .orElseThrow(() -> new BadRequestException("Selected leave type does not exist."));
        if (!leaveType.isActive()) {
            throw new BadRequestException("Selected leave type is currently inactive.");
        }

        // Reject overlapping PENDING or APPROVED leave requests
        boolean overlaps = leaveRequestRepository.existsOverlappingRequest(
                employee.getId(),
                List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                req.fromDate(),
                req.toDate());
        if (overlaps) {
            throw new BadRequestException("You already have a PENDING or APPROVED leave request overlapping these dates.");
        }

        WorkingDaysPreviewDto preview = previewWorkingDays(req.fromDate(), req.toDate());
        BigDecimal totalDays = preview.workingDays();
        if (totalDays.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Selected date range contains only weekends or company holidays (0 working days).");
        }

        // Reserve pending balance for paid leave types
        int year = req.fromDate().getYear();
        LeaveBalance balance = leaveBalanceService.getOrCreateBalance(employee, leaveType, year);
        if (leaveType.isPaid()) {
            if (balance.getAvailableDays().compareTo(totalDays) < 0) {
                throw new BadRequestException(String.format(
                        "Insufficient %s balance. Available: %s day(s), Requested: %s day(s).",
                        leaveType.getName(), balance.getAvailableDays(), totalDays));
            }
            balance.setPendingDays(balance.getPendingDays().add(totalDays));
            leaveBalanceRepository.save(balance);
        }

        LeaveRequest lr = new LeaveRequest();
        lr.setEmployee(employee);
        lr.setLeaveType(leaveType);
        lr.setFromDate(req.fromDate());
        lr.setToDate(req.toDate());
        lr.setTotalDays(totalDays);
        lr.setReason(req.reason().trim());
        lr.setStatus(LeaveStatus.PENDING);

        return toDto(leaveRequestRepository.save(lr));
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestDto> getMyRequests(String statusParam) {
        Employee employee = authService.getCurrentEmployee();
        List<LeaveRequest> list;
        if (statusParam != null && !statusParam.isBlank()) {
            LeaveStatus status = parseStatus(statusParam);
            list = leaveRequestRepository.findByEmployeeIdAndStatusOrderByCreatedAtDesc(employee.getId(), status);
        } else {
            list = leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(employee.getId());
        }
        return list.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestDto> getPendingForApprover() {
        Employee current = authService.getCurrentEmployee();
        Role role = current.getUser().getRole();
        List<LeaveRequest> list;
        if (role == Role.ADMIN) {
            list = leaveRequestRepository.searchRequests(
                    LeaveStatus.PENDING, null, null, null, null, null, null);
        } else if (role == Role.MANAGER) {
            list = leaveRequestRepository.findByManagerAndStatus(current.getId(), LeaveStatus.PENDING);
        } else {
            throw new ForbiddenException("Only Managers and Admins can view pending approvals.");
        }
        return list.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestDto> search(
            String statusParam, Long leaveTypeId, Long departmentId,
            LocalDate fromDate, LocalDate toDate, String search) {
        Employee current = authService.getCurrentEmployee();
        Role role = current.getUser().getRole();
        LeaveStatus status = (statusParam != null && !statusParam.isBlank()) ? parseStatus(statusParam) : null;
        Long managerFilter = null;
        if (role == Role.MANAGER) {
            managerFilter = current.getId();
        } else if (role != Role.ADMIN) {
            throw new ForbiddenException("Only Managers and Admins can search team/company leave requests.");
        }
        return leaveRequestRepository.searchRequests(
                        status, leaveTypeId, departmentId, managerFilter, fromDate, toDate,
                        (search == null || search.isBlank()) ? null : search.trim())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public LeaveRequestDto getById(Long id) {
        Employee current = authService.getCurrentEmployee();
        LeaveRequest lr = findRequest(id);
        Role role = current.getUser().getRole();

        boolean isOwner = lr.getEmployee().getId().equals(current.getId());
        boolean isManagerOfOwner = lr.getEmployee().getManager() != null
                && lr.getEmployee().getManager().getId().equals(current.getId());

        if (role != Role.ADMIN && !isOwner && !(role == Role.MANAGER && isManagerOfOwner)) {
            throw new ForbiddenException("You do not have permission to view this leave request.");
        }
        return toDto(lr);
    }

    @Transactional
    public LeaveRequestDto approve(Long id, LeaveDecisionRequest decision) {
        Employee approver = authService.getCurrentEmployee();
        LeaveRequest lr = findRequest(id);

        verifyCanDecide(approver, lr);
        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only PENDING requests can be approved. Current status: " + lr.getStatus());
        }

        // Atomically move pending_days -> used_days
        LeaveBalance balance = leaveBalanceService.getOrCreateBalance(
                lr.getEmployee(), lr.getLeaveType(), lr.getFromDate().getYear());
        if (lr.getLeaveType().isPaid()) {
            BigDecimal newPending = balance.getPendingDays().subtract(lr.getTotalDays()).max(BigDecimal.ZERO);
            BigDecimal newUsed = balance.getUsedDays().add(lr.getTotalDays());
            if (newUsed.compareTo(balance.getEntitledDays()) > 0) {
                throw new BadRequestException("Insufficient leave balance to approve this request.");
            }
            balance.setPendingDays(newPending);
            balance.setUsedDays(newUsed);
            leaveBalanceRepository.save(balance);
        } else {
            // Track LWP days used without deducting any entitlement
            balance.setUsedDays(balance.getUsedDays().add(lr.getTotalDays()));
            leaveBalanceRepository.save(balance);
        }

        lr.setStatus(LeaveStatus.APPROVED);
        lr.setApprovedBy(approver);
        lr.setManagerComment(decision != null && decision.comment() != null ? decision.comment().trim() : null);
        lr.setDecidedAt(LocalDateTime.now());
        return toDto(leaveRequestRepository.save(lr));
    }

    @Transactional
    public LeaveRequestDto reject(Long id, LeaveDecisionRequest decision) {
        Employee approver = authService.getCurrentEmployee();
        LeaveRequest lr = findRequest(id);

        verifyCanDecide(approver, lr);
        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only PENDING requests can be rejected. Current status: " + lr.getStatus());
        }
        String comment = (decision != null && decision.comment() != null) ? decision.comment().trim() : "";
        if (comment.isEmpty()) {
            throw new BadRequestException("Please provide a reason/comment when rejecting a leave request.");
        }

        releasePendingBalance(lr);

        lr.setStatus(LeaveStatus.REJECTED);
        lr.setApprovedBy(approver);
        lr.setManagerComment(comment);
        lr.setDecidedAt(LocalDateTime.now());
        return toDto(leaveRequestRepository.save(lr));
    }

    @Transactional
    public LeaveRequestDto cancel(Long id) {
        Employee current = authService.getCurrentEmployee();
        LeaveRequest lr = findRequest(id);

        if (!lr.getEmployee().getId().equals(current.getId())) {
            throw new ForbiddenException("You can only cancel your own leave requests.");
        }
        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only PENDING leave requests can be cancelled.");
        }

        releasePendingBalance(lr);

        lr.setStatus(LeaveStatus.CANCELLED);
        lr.setDecidedAt(LocalDateTime.now());
        return toDto(leaveRequestRepository.save(lr));
    }

    @Transactional(readOnly = true)
    public CalendarDataDto getCalendarData(int year, int month, Long departmentId) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        List<LeaveRequestDto> leaves = leaveRequestRepository.findApprovedBetween(start, end, departmentId)
                .stream()
                .map(this::toDto)
                .toList();
        List<HolidayDto> holidays = holidayService.getAll(year).stream()
                .filter(h -> !h.holidayDate().isBefore(start) && !h.holidayDate().isAfter(end))
                .toList();
        return new CalendarDataDto(year, month, leaves, holidays);
    }

    @Transactional(readOnly = true)
    public ReportSummaryDto getReport(LocalDate fromDate, LocalDate toDate, Long departmentId, String statusParam) {
        Employee current = authService.getCurrentEmployee();
        Role role = current.getUser().getRole();
        Long managerScope = (role == Role.MANAGER) ? current.getId() : null;
        LeaveStatus status = (statusParam != null && !statusParam.isBlank()) ? parseStatus(statusParam) : null;
        List<LeaveRequestDto> requests = leaveRequestRepository
                .searchRequests(status, null, departmentId, managerScope, fromDate, toDate, null)
                .stream()
                .map(this::toDto)
                .toList();

        long pending = 0, approved = 0, rejected = 0, cancelled = 0;
        BigDecimal totalApprovedDays = BigDecimal.ZERO;
        Map<String, BigDecimal> byType = new LinkedHashMap<>();
        Map<String, Long> byDept = new LinkedHashMap<>();

        for (LeaveRequestDto r : requests) {
            switch (r.status()) {
                case "PENDING" -> pending++;
                case "APPROVED" -> {
                    approved++;
                    totalApprovedDays = totalApprovedDays.add(r.totalDays());
                    byType.merge(r.leaveTypeName(), r.totalDays(), BigDecimal::add);
                }
                case "REJECTED" -> rejected++;
                case "CANCELLED" -> cancelled++;
            }
            String dept = r.departmentName() != null ? r.departmentName() : "Unassigned";
            byDept.merge(dept, 1L, Long::sum);
        }

        return new ReportSummaryDto(
                requests.size(), pending, approved, rejected, cancelled,
                totalApprovedDays, byType, byDept, requests);
    }

    private void releasePendingBalance(LeaveRequest lr) {
        if (!lr.getLeaveType().isPaid()) return;
        leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndLeaveYear(
                        lr.getEmployee().getId(), lr.getLeaveType().getId(), lr.getFromDate().getYear())
                .ifPresent(balance -> {
                    balance.setPendingDays(balance.getPendingDays().subtract(lr.getTotalDays()).max(BigDecimal.ZERO));
                    leaveBalanceRepository.save(balance);
                });
    }

    private void verifyCanDecide(Employee approver, LeaveRequest lr) {
        if (approver.getId().equals(lr.getEmployee().getId())) {
            throw new ForbiddenException("You cannot approve or reject your own leave request.");
        }
        Role role = approver.getUser().getRole();
        if (role == Role.ADMIN) return;
        if (role == Role.MANAGER) {
            boolean isDirectManager = lr.getEmployee().getManager() != null
                    && lr.getEmployee().getManager().getId().equals(approver.getId());
            if (!isDirectManager) {
                throw new ForbiddenException("Managers can only decide leave requests for their assigned team members.");
            }
            return;
        }
        throw new ForbiddenException("Employees are not authorized to approve or reject leave requests.");
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null || toDate == null) {
            throw new BadRequestException("Start date and end date are required.");
        }
        if (toDate.isBefore(fromDate)) {
            throw new BadRequestException("Start date must be on or before the end date.");
        }
        if (fromDate.getYear() != toDate.getYear()) {
            throw new BadRequestException("Please submit separate leave requests if dates span across two calendar years.");
        }
    }

    private LeaveRequest findRequest(Long id) {
        return leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
    }

    private LeaveStatus parseStatus(String value) {
        try {
            return LeaveStatus.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new BadRequestException("Invalid status. Use PENDING, APPROVED, REJECTED, or CANCELLED.");
        }
    }

    public LeaveRequestDto toDto(LeaveRequest lr) {
        return new LeaveRequestDto(
                lr.getId(),
                lr.getEmployee().getId(),
                lr.getEmployee().getEmployeeCode(),
                lr.getEmployee().getFullName(),
                lr.getEmployee().getDepartment() != null ? lr.getEmployee().getDepartment().getName() : null,
                lr.getLeaveType().getId(),
                lr.getLeaveType().getCode(),
                lr.getLeaveType().getName(),
                lr.getLeaveType().isPaid(),
                lr.getFromDate(),
                lr.getToDate(),
                lr.getTotalDays(),
                lr.getReason(),
                lr.getStatus().name(),
                lr.getApprovedBy() != null ? lr.getApprovedBy().getId() : null,
                lr.getApprovedBy() != null ? lr.getApprovedBy().getFullName() : null,
                lr.getManagerComment(),
                lr.getDecidedAt(),
                lr.getCreatedAt()
        );
    }
}
