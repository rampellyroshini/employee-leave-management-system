package com.employeeleave;

import com.employeeleave.dto.Dtos.LeaveApplyRequest;
import com.employeeleave.dto.Dtos.WorkingDaysPreviewDto;
import com.employeeleave.entity.Employee;
import com.employeeleave.entity.LeaveType;
import com.employeeleave.exception.BadRequestException;
import com.employeeleave.repository.EmployeeRepository;
import com.employeeleave.repository.LeaveTypeRepository;
import com.employeeleave.service.LeaveRequestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class LeaveRequestServiceTest {

    @Autowired
    private LeaveRequestService leaveRequestService;

    @Autowired
    private LeaveTypeRepository leaveTypeRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void contextLoadsAndSeedsDemoData() {
        assertTrue(employeeRepository.count() >= 4, "Demo employees should be seeded automatically");
        assertTrue(leaveTypeRepository.findByCodeIgnoreCase("CL").isPresent(), "CL leave type should exist");
    }

    @Test
    @WithMockUser(username = "john@elms.com", roles = "EMPLOYEE")
    void previewDaysExcludesWeekends() {
        // Pick a known Monday-to-Sunday week in March 2026 (2026-03-09 Mon .. 2026-03-15 Sun)
        WorkingDaysPreviewDto preview = leaveRequestService.previewWorkingDays(
                LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 15));
        assertEquals(BigDecimal.valueOf(5), preview.workingDays());
        assertEquals(2L, preview.weekendsExcluded());
    }

    @Test
    @WithMockUser(username = "john@elms.com", roles = "EMPLOYEE")
    void rejectsStartDateAfterEndDate() {
        LeaveType cl = leaveTypeRepository.findByCodeIgnoreCase("CL").orElseThrow();
        LeaveApplyRequest badReq = new LeaveApplyRequest(
                cl.getId(),
                LocalDate.of(2026, 6, 15),
                LocalDate.of(2026, 6, 10),
                "Invalid range");
        assertThrows(BadRequestException.class, () -> leaveRequestService.apply(badReq));
    }

    @Test
    @WithMockUser(username = "john@elms.com", roles = "EMPLOYEE")
    void employeeCannotApproveOwnRequest() {
        Employee john = employeeRepository.findByUserEmailIgnoreCase("john@elms.com").orElseThrow();
        LeaveType pl = leaveTypeRepository.findByCodeIgnoreCase("PL").orElseThrow();

        var created = leaveRequestService.apply(new LeaveApplyRequest(
                pl.getId(),
                LocalDate.of(2026, 7, 6),
                LocalDate.of(2026, 7, 7),
                "Personal trip"));
        assertEquals(john.getId(), created.employeeId());
        assertEquals("PENDING", created.status());

        assertThrows(Exception.class, () -> leaveRequestService.approve(created.id(), null));
    }
}
