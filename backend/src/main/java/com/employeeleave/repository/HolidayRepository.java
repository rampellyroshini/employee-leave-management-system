package com.employeeleave.repository;

import com.employeeleave.entity.Holiday;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface HolidayRepository extends JpaRepository<Holiday, Long> {
    List<Holiday> findAllByOrderByHolidayDateAsc();
    List<Holiday> findByHolidayDateBetweenOrderByHolidayDateAsc(LocalDate startDate, LocalDate endDate);

    @Query("""
            SELECT COUNT(h) > 0 FROM Holiday h
            WHERE h.holidayDate = :holidayDate
              AND LOWER(h.regionOrLocation) = LOWER(:regionOrLocation)
            """)
    boolean existsByHolidayDateAndRegion(
            @Param("holidayDate") LocalDate holidayDate,
            @Param("regionOrLocation") String regionOrLocation
    );
}
