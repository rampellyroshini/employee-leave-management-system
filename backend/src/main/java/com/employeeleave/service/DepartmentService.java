package com.employeeleave.service;

import com.employeeleave.dto.Dtos.DepartmentDto;
import com.employeeleave.dto.Dtos.DepartmentRequest;
import com.employeeleave.entity.Department;
import com.employeeleave.entity.Employee;
import com.employeeleave.exception.BadRequestException;
import com.employeeleave.exception.ResourceNotFoundException;
import com.employeeleave.repository.DepartmentRepository;
import com.employeeleave.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    public DepartmentService(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto> getAll(boolean activeOnly) {
        List<Department> departments = activeOnly
                ? departmentRepository.findByActiveTrueOrderByNameAsc()
                : departmentRepository.findAllByOrderByNameAsc();
        return departments.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public DepartmentDto getById(Long id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        return toDto(dept);
    }

    @Transactional
    public DepartmentDto create(DepartmentRequest request) {
        String name = request.name().trim();
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new BadRequestException("Department name already exists.");
        }
        Department dept = new Department();
        dept.setName(name);
        dept.setDescription(request.description() != null ? request.description().trim() : null);
        dept.setActive(request.active() == null || request.active());
        if (request.managerEmployeeId() != null) {
            Employee manager = employeeRepository.findById(request.managerEmployeeId())
                    .orElseThrow(() -> new BadRequestException("Selected manager does not exist."));
            dept.setManager(manager);
        }
        return toDto(departmentRepository.save(dept));
    }

    @Transactional
    public DepartmentDto update(Long id, DepartmentRequest request) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        String name = request.name().trim();
        departmentRepository.findByNameIgnoreCase(name).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BadRequestException("Another department with this name already exists.");
            }
        });
        dept.setName(name);
        dept.setDescription(request.description() != null ? request.description().trim() : null);
        if (request.active() != null) {
            dept.setActive(request.active());
        }
        if (request.managerEmployeeId() != null) {
            Employee manager = employeeRepository.findById(request.managerEmployeeId())
                    .orElseThrow(() -> new BadRequestException("Selected manager does not exist."));
            dept.setManager(manager);
        } else {
            dept.setManager(null);
        }
        return toDto(departmentRepository.save(dept));
    }

    @Transactional
    public void deactivate(Long id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        dept.setActive(false);
        departmentRepository.save(dept);
    }

    private DepartmentDto toDto(Department d) {
        long count = employeeRepository.findByDepartmentIdAndActiveTrueOrderByFullNameAsc(d.getId()).size();
        return new DepartmentDto(
                d.getId(),
                d.getName(),
                d.getDescription(),
                d.getManager() != null ? d.getManager().getId() : null,
                d.getManager() != null ? d.getManager().getFullName() : null,
                d.isActive(),
                count
        );
    }
}
