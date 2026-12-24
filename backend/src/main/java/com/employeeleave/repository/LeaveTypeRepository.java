package com.employeeleave.repository;

import com.employeeleave.entity.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeaveTypeRepository extends JpaRepository<LeaveType, Long> {
    Optional<LeaveType> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByNameIgnoreCase(String name);
    List<LeaveType> findByActiveTrueOrderByCodeAsc();
    List<LeaveType> findAllByOrderByCodeAsc();
}
