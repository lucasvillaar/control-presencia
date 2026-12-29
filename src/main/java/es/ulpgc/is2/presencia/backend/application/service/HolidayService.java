package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.application.dto.HolidayDto;
import es.ulpgc.is2.presencia.backend.application.port.in.HolidayUseCase;
import es.ulpgc.is2.presencia.backend.application.port.out.HolidayRepository;
import es.ulpgc.is2.presencia.backend.domain.DomainException;
import es.ulpgc.is2.presencia.backend.domain.Holiday;
import es.ulpgc.is2.presencia.backend.domain.HolidayCalendar;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class HolidayService implements HolidayUseCase {
    private final HolidayRepository holidayRepository;

    public HolidayService(HolidayRepository holidayRepository) {
        this.holidayRepository = Objects.requireNonNull(holidayRepository, "HolidayRepository cannot be null");
    }

    @Override
    public synchronized HolidayDto addHoliday(LocalDate date, String name) {
        Holiday holiday = new Holiday(date, name);
        requireFreeDate(date);
        holidayRepository.save(holiday);
        return HolidayDto.fromDomain(holiday);
    }

    @Override
    public List<HolidayDto> listHolidays() {
        return holidayRepository.findAll().stream().map(HolidayDto::fromDomain).toList();
    }

    private void requireFreeDate(LocalDate date) {
        new HolidayCalendar(holidayRepository.findAll()).holidayOn(date).ifPresent(existing -> {
            throw new DomainException("There is already a holiday on " + date + ": " + existing.name());
        });
    }
}
