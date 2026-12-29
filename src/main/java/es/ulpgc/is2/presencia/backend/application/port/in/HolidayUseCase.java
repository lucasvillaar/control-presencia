package es.ulpgc.is2.presencia.backend.application.port.in;

import es.ulpgc.is2.presencia.backend.application.dto.HolidayDto;

import java.time.LocalDate;
import java.util.List;

public interface HolidayUseCase {
    HolidayDto addHoliday(LocalDate date, String name);
    List<HolidayDto> listHolidays();
}
