package com.employeeleave.repository;

import com.employeeleave.entity.Holiday;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface HolidayRepository extends JpaRepository<Holiday, Long> {
    List<Holiday> findAllByOrderByHolidayDateAsc();
    List<Holiday> findByHolidayDateBetweenOrderByHolidayDateAsc(LocalDate startDate, LocalDate endDate);
    boolean existsByHolidayDateAndRegionOrLocationIgnoreCase(LocalDate holidayDate, String regionOrLocation);
}
