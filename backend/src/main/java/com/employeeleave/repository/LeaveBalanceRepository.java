package com.employeeleave.repository;

import com.employeeleave.entity.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {
    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeIdAndLeaveYear(Long employeeId, Long leaveTypeId, int leaveYear);
    List<LeaveBalance> findByEmployeeIdAndLeaveYearOrderByLeaveTypeCodeAsc(Long employeeId, int leaveYear);
    List<LeaveBalance> findByLeaveYear(int leaveYear);
}
