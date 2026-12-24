package com.employeeleave.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class Dtos {
    private Dtos() {}

    // -------- Auth --------
    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required") @Size(max = 150) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Password is required") @Size(min = 6, max = 100, message = "Password must be at least 6 characters") String password,
            String phone,
            String jobTitle,
            Long departmentId
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required") @Size(min = 6, max = 100, message = "New password must be at least 6 characters") String newPassword
    ) {}

    public record AuthResponse(
            String token,
            String tokenType,
            long expiresInMs,
            UserProfileDto user
    ) {}

    public record UserProfileDto(
            Long userId,
            Long employeeId,
            String employeeCode,
            String fullName,
            String email,
            String role,
            String phone,
            String jobTitle,
            Long departmentId,
            String departmentName,
            Long managerId,
            String managerName,
            LocalDate joiningDate,
            boolean active
    ) {}

    public record ProfileUpdateRequest(
            @NotBlank(message = "Full name is required") @Size(max = 150) String fullName,
            @Size(max = 30) String phone,
            @Size(max = 100) String jobTitle
    ) {}

    // -------- Department --------
    public record DepartmentRequest(
            @NotBlank(message = "Department name is required") @Size(max = 100) String name,
            @Size(max = 255) String description,
            Long managerEmployeeId,
            Boolean active
    ) {}

    public record DepartmentDto(
            Long id,
            String name,
            String description,
            Long managerEmployeeId,
            String managerName,
            boolean active,
            long employeeCount
    ) {}

    // -------- Employee --------
    public record EmployeeCreateRequest(
            @NotBlank(message = "Full name is required") @Size(max = 150) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Password is required") @Size(min = 6, max = 100) String password,
            @NotBlank(message = "Role is required") String role,
            String employeeCode,
            String phone,
            String jobTitle,
            Long departmentId,
            Long managerId,
            LocalDate joiningDate
    ) {}

    public record EmployeeUpdateRequest(
            @NotBlank(message = "Full name is required") @Size(max = 150) String fullName,
            @NotBlank(message = "Role is required") String role,
            String phone,
            String jobTitle,
            Long departmentId,
            Long managerId,
            LocalDate joiningDate,
            Boolean active
    ) {}

    public record EmployeeDto(
            Long id,
            Long userId,
            String employeeCode,
            String fullName,
            String email,
            String role,
            String phone,
            String jobTitle,
            Long departmentId,
            String departmentName,
            Long managerId,
            String managerName,
            LocalDate joiningDate,
            boolean active
    ) {}

    // -------- Leave Type --------
    public record LeaveTypeRequest(
            @NotBlank(message = "Code is required") @Size(max = 15) String code,
            @NotBlank(message = "Name is required") @Size(max = 100) String name,
            @Size(max = 255) String description,
            @Min(value = 0, message = "Entitlement cannot be negative") int annualEntitlement,
            boolean paid,
            Boolean active
    ) {}

    public record LeaveTypeDto(
            Long id,
            String code,
            String name,
            String description,
            int annualEntitlement,
            boolean paid,
            boolean active
    ) {}

    // -------- Leave Balance --------
    public record LeaveBalanceDto(
            Long id,
            Long employeeId,
            String employeeName,
            Long leaveTypeId,
            String leaveTypeCode,
            String leaveTypeName,
            boolean paid,
            int leaveYear,
            BigDecimal entitledDays,
            BigDecimal usedDays,
            BigDecimal pendingDays,
            BigDecimal availableDays
    ) {}

    // -------- Leave Request --------
    public record LeaveApplyRequest(
            @NotNull(message = "Leave type is required") Long leaveTypeId,
            @NotNull(message = "Start date is required") LocalDate fromDate,
            @NotNull(message = "End date is required") LocalDate toDate,
            @NotBlank(message = "Reason is required") @Size(max = 500) String reason
    ) {}

    public record LeaveDecisionRequest(
            @Size(max = 500) String comment
    ) {}

    public record LeaveRequestDto(
            Long id,
            Long employeeId,
            String employeeCode,
            String employeeName,
            String departmentName,
            Long leaveTypeId,
            String leaveTypeCode,
            String leaveTypeName,
            boolean paid,
            LocalDate fromDate,
            LocalDate toDate,
            BigDecimal totalDays,
            String reason,
            String status,
            Long approvedById,
            String approvedByName,
            String managerComment,
            LocalDateTime decidedAt,
            LocalDateTime createdAt
    ) {}

    public record WorkingDaysPreviewDto(
            LocalDate fromDate,
            LocalDate toDate,
            BigDecimal workingDays,
            long calendarDays,
            long weekendsExcluded,
            long holidaysExcluded
    ) {}

    // -------- Holiday --------
    public record HolidayRequest(
            @NotNull(message = "Holiday date is required") LocalDate holidayDate,
            @NotBlank(message = "Holiday name is required") @Size(max = 120) String name,
            @Size(max = 100) String regionOrLocation
    ) {}

    public record HolidayDto(
            Long id,
            LocalDate holidayDate,
            String name,
            String regionOrLocation
    ) {}

    // -------- Dashboard & Calendar --------
    public record DashboardSummaryDto(
            String role,
            long totalEmployees,
            long activeDepartments,
            long pendingRequests,
            long approvedRequests,
            long rejectedRequests,
            long cancelledRequests,
            long onLeaveToday,
            BigDecimal totalAvailablePaidDays,
            List<LeaveBalanceDto> myBalances,
            List<LeaveRequestDto> recentRequests
    ) {}

    public record CalendarDataDto(
            int year,
            int month,
            List<LeaveRequestDto> approvedLeaves,
            List<HolidayDto> holidays
    ) {}

    public record ReportSummaryDto(
            long totalRequests,
            long pendingCount,
            long approvedCount,
            long rejectedCount,
            long cancelledCount,
            BigDecimal totalApprovedDays,
            Map<String, BigDecimal> daysByLeaveType,
            Map<String, Long> countByDepartment,
            List<LeaveRequestDto> requests
    ) {}
}
