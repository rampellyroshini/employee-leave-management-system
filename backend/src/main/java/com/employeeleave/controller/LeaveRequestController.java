package com.employeeleave.controller;

import com.employeeleave.dto.Dtos.*;
import com.employeeleave.service.LeaveRequestService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/leave-requests")
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;

    public LeaveRequestController(LeaveRequestService leaveRequestService) {
        this.leaveRequestService = leaveRequestService;
    }

    @GetMapping("/preview-days")
    public ResponseEntity<WorkingDaysPreviewDto> previewDays(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(leaveRequestService.previewWorkingDays(fromDate, toDate));
    }

    @PostMapping
    public ResponseEntity<LeaveRequestDto> apply(@Valid @RequestBody LeaveApplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(leaveRequestService.apply(request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<LeaveRequestDto>> getMyRequests(
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(leaveRequestService.getMyRequests(status));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<List<LeaveRequestDto>> getPending() {
        return ResponseEntity.ok(leaveRequestService.getPendingForApprover());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<List<LeaveRequestDto>> search(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long leaveTypeId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(
                leaveRequestService.search(status, leaveTypeId, departmentId, fromDate, toDate, search));
    }

    @GetMapping("/calendar")
    public ResponseEntity<CalendarDataDto> getCalendar(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId) {
        LocalDate now = LocalDate.now();
        int targetYear = year != null ? year : now.getYear();
        int targetMonth = month != null ? month : now.getMonthValue();
        return ResponseEntity.ok(leaveRequestService.getCalendarData(targetYear, targetMonth, departmentId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LeaveRequestDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(leaveRequestService.getById(id));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<LeaveRequestDto> approve(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveDecisionRequest decision) {
        return ResponseEntity.ok(leaveRequestService.approve(id, decision));
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<LeaveRequestDto> reject(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveDecisionRequest decision) {
        return ResponseEntity.ok(leaveRequestService.reject(id, decision));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<LeaveRequestDto> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(leaveRequestService.cancel(id));
    }
}
