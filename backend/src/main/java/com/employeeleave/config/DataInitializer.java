package com.employeeleave.config;

import com.employeeleave.entity.*;
import com.employeeleave.repository.*;
import com.employeeleave.service.LeaveBalanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final HolidayRepository holidayRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceService leaveBalanceService;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedDemoData;

    public DataInitializer(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            EmployeeRepository employeeRepository,
            LeaveTypeRepository leaveTypeRepository,
            HolidayRepository holidayRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            LeaveRequestRepository leaveRequestRepository,
            LeaveBalanceService leaveBalanceService,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed-demo-data:true}") boolean seedDemoData) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.leaveTypeRepository = leaveTypeRepository;
        this.holidayRepository = holidayRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.leaveBalanceService = leaveBalanceService;
        this.passwordEncoder = passwordEncoder;
        this.seedDemoData = seedDemoData;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedDemoData || userRepository.count() > 0) {
            return;
        }
        log.info("Seeding initial demo data for Employee Leave Management System...");

        // 1. Departments
        Department eng = saveDept("Engineering", "Software development and platform engineering");
        Department hr = saveDept("Human Resources", "People operations, hiring, and employee welfare");
        Department fin = saveDept("Finance", "Accounting, payroll, and budgeting");

        // 2. Leave Types (Section 3.4 of Blueprint)
        LeaveType cl = saveLeaveType("CL", "Casual Leave", "Personal matters or short absences", 12, true);
        LeaveType sl = saveLeaveType("SL", "Sick Leave", "Illness or medical rest", 10, true);
        saveLeaveType("EL", "Earned Leave", "Leave accrued through service", 15, true);
        saveLeaveType("PL", "Paid Leave", "Approved absence with pay", 10, true);
        saveLeaveType("LWP", "Leave Without Pay", "Unpaid absence tracked separately", 0, false);

        // 3. Company Holidays (current year)
        int year = LocalDate.now().getYear();
        saveHoliday(LocalDate.of(year, 1, 1), "New Year's Day", "All Locations");
        saveHoliday(LocalDate.of(year, 1, 26), "Republic Day", "India");
        saveHoliday(LocalDate.of(year, 5, 1), "Labor Day", "All Locations");
        saveHoliday(LocalDate.of(year, 8, 15), "Independence Day", "India");
        saveHoliday(LocalDate.of(year, 10, 2), "Gandhi Jayanti", "India");
        saveHoliday(LocalDate.of(year, 12, 25), "Christmas Day", "All Locations");

        // 4. Demo Users & Employees
        Employee admin = createAccount("admin@elms.com", "Admin@123", Role.ADMIN,
                "EMP-001", "Roshini Admin", "HR & System Administrator", "+91-9800000001", hr, null);
        Employee manager = createAccount("manager@elms.com", "Manager@123", Role.MANAGER,
                "EMP-002", "Arjun Mehta", "Engineering Manager", "+91-9800000002", eng, admin);
        Employee john = createAccount("john@elms.com", "Employee@123", Role.EMPLOYEE,
                "EMP-003", "John Rao", "Software Engineer", "+91-9800000003", eng, manager);
        Employee priya = createAccount("priya@elms.com", "Employee@123", Role.EMPLOYEE,
                "EMP-004", "Priya Sharma", "QA Engineer", "+91-9800000004", eng, manager);
        createAccount("sneha@elms.com", "Employee@123", Role.EMPLOYEE,
                "EMP-005", "Sneha Patel", "Finance Analyst", "+91-9800000005", fin, admin);

        eng.setManager(manager);
        hr.setManager(admin);
        departmentRepository.save(eng);
        departmentRepository.save(hr);

        // 5. Initialize balances for current year
        for (Employee emp : employeeRepository.findAll()) {
            leaveBalanceService.initializeBalancesForEmployee(emp, year);
        }

        // 6. Seed 2 realistic leave requests so dashboards look alive immediately
        LeaveRequest pendingReq = new LeaveRequest();
        pendingReq.setEmployee(john);
        pendingReq.setLeaveType(cl);
        LocalDate nextMon = LocalDate.now().plusDays(4);
        while (nextMon.getDayOfWeek().getValue() >= 6) {
            nextMon = nextMon.plusDays(1);
        }
        pendingReq.setFromDate(nextMon);
        pendingReq.setToDate(nextMon.plusDays(1).getDayOfWeek().getValue() >= 6 ? nextMon : nextMon.plusDays(1));
        BigDecimal pendingDays = BigDecimal.valueOf(pendingReq.getFromDate().equals(pendingReq.getToDate()) ? 1 : 2);
        pendingReq.setTotalDays(pendingDays);
        pendingReq.setReason("Attending a family function out of town.");
        pendingReq.setStatus(LeaveStatus.PENDING);
        leaveRequestRepository.save(pendingReq);

        LeaveBalance johnCl = leaveBalanceService.getOrCreateBalance(john, cl, year);
        johnCl.setPendingDays(pendingDays);
        leaveBalanceRepository.save(johnCl);

        LeaveRequest approvedReq = new LeaveRequest();
        approvedReq.setEmployee(priya);
        approvedReq.setLeaveType(sl);
        LocalDate lastWed = LocalDate.now().minusDays(7);
        while (lastWed.getDayOfWeek().getValue() >= 6) {
            lastWed = lastWed.minusDays(1);
        }
        approvedReq.setFromDate(lastWed);
        approvedReq.setToDate(lastWed);
        approvedReq.setTotalDays(BigDecimal.ONE);
        approvedReq.setReason("Fever and routine medical checkup.");
        approvedReq.setStatus(LeaveStatus.APPROVED);
        approvedReq.setApprovedBy(manager);
        approvedReq.setManagerComment("Take care and rest well.");
        approvedReq.setDecidedAt(java.time.LocalDateTime.now().minusDays(6));
        leaveRequestRepository.save(approvedReq);

        LeaveBalance priyaSl = leaveBalanceService.getOrCreateBalance(priya, sl, year);
        priyaSl.setUsedDays(BigDecimal.ONE);
        leaveBalanceRepository.save(priyaSl);

        log.info("Demo data ready! Login accounts: admin@elms.com / Admin@123 | manager@elms.com / Manager@123 | john@elms.com / Employee@123");
    }

    private Department saveDept(String name, String description) {
        Department d = new Department();
        d.setName(name);
        d.setDescription(description);
        d.setActive(true);
        return departmentRepository.save(d);
    }

    private LeaveType saveLeaveType(String code, String name, String desc, int entitlement, boolean paid) {
        LeaveType lt = new LeaveType();
        lt.setCode(code);
        lt.setName(name);
        lt.setDescription(desc);
        lt.setAnnualEntitlement(entitlement);
        lt.setPaid(paid);
        lt.setActive(true);
        return leaveTypeRepository.save(lt);
    }

    private void saveHoliday(LocalDate date, String name, String region) {
        Holiday h = new Holiday();
        h.setHolidayDate(date);
        h.setName(name);
        h.setRegionOrLocation(region);
        holidayRepository.save(h);
    }

    private Employee createAccount(
            String email, String rawPassword, Role role,
            String code, String fullName, String jobTitle, String phone,
            Department department, Employee manager) {
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setEnabled(true);
        u = userRepository.save(u);

        Employee e = new Employee();
        e.setUser(u);
        e.setEmployeeCode(code);
        e.setFullName(fullName);
        e.setJobTitle(jobTitle);
        e.setPhone(phone);
        e.setDepartment(department);
        e.setManager(manager);
        e.setJoiningDate(LocalDate.now().minusMonths(6));
        e.setActive(true);
        return employeeRepository.save(e);
    }
}
