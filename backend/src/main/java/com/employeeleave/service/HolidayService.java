package com.employeeleave.service;

import com.employeeleave.dto.Dtos.HolidayDto;
import com.employeeleave.dto.Dtos.HolidayRequest;
import com.employeeleave.entity.Holiday;
import com.employeeleave.exception.BadRequestException;
import com.employeeleave.exception.ResourceNotFoundException;
import com.employeeleave.repository.HolidayRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class HolidayService {

    private final HolidayRepository holidayRepository;

    public HolidayService(HolidayRepository holidayRepository) {
        this.holidayRepository = holidayRepository;
    }

    @Transactional(readOnly = true)
    public List<HolidayDto> getAll(Integer year) {
        List<Holiday> holidays;
        if (year != null) {
            holidays = holidayRepository.findByHolidayDateBetweenOrderByHolidayDateAsc(
                    LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        } else {
            holidays = holidayRepository.findAllByOrderByHolidayDateAsc();
        }
        return holidays.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Set<LocalDate> getHolidayDatesBetween(LocalDate start, LocalDate end) {
        return holidayRepository.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end)
                .stream()
                .map(Holiday::getHolidayDate)
                .collect(Collectors.toSet());
    }

    @Transactional
    public HolidayDto create(HolidayRequest request) {
        String region = (request.regionOrLocation() == null || request.regionOrLocation().isBlank())
                ? "All Locations"
                : request.regionOrLocation().trim();
        if (holidayRepository.existsByHolidayDateAndRegionOrLocationIgnoreCase(request.holidayDate(), region)) {
            throw new BadRequestException("A holiday already exists for this date and location.");
        }
        Holiday holiday = new Holiday();
        holiday.setHolidayDate(request.holidayDate());
        holiday.setName(request.name().trim());
        holiday.setRegionOrLocation(region);
        return toDto(holidayRepository.save(holiday));
    }

    @Transactional
    public void delete(Long id) {
        Holiday holiday = holidayRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Holiday not found."));
        holidayRepository.delete(holiday);
    }

    public HolidayDto toDto(Holiday h) {
        return new HolidayDto(h.getId(), h.getHolidayDate(), h.getName(), h.getRegionOrLocation());
    }
}
