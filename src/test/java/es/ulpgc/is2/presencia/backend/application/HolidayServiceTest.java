package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.dto.HolidayDto;
import es.ulpgc.is2.presencia.backend.application.service.HolidayService;
import es.ulpgc.is2.presencia.backend.domain.DomainException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HolidayServiceTest {
    private static final LocalDate EPIPHANY = LocalDate.of(2026, 1, 6);

    private final HolidayService service = new HolidayService(new FakeHolidayRepository());

    @Test
    void addsAHolidayOnlyOncePerDate() {
        service.addHoliday(EPIPHANY, "Reyes");

        assertThrows(DomainException.class, () -> service.addHoliday(EPIPHANY, "Otro"));
        assertThrows(DomainException.class, () -> service.addHoliday(EPIPHANY.plusDays(1), " "));
        assertEquals(List.of(new HolidayDto("2026-01-06", "Reyes")), service.listHolidays());
    }
}
