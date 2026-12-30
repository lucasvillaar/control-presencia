package es.ulpgc.is2.presencia.backend.infrastructure.web;

import es.ulpgc.is2.presencia.backend.application.dto.HolidayDto;
import es.ulpgc.is2.presencia.backend.application.port.in.HolidayUseCase;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class HolidayRoutes {
    private final HolidayUseCase holidays;

    public HolidayRoutes(HolidayUseCase holidays) {
        this.holidays = Objects.requireNonNull(holidays, "HolidayUseCase cannot be null");
    }

    public List<Route> routes() {
        return List.of(
                Route.of("GET", "/api/holidays", 200, request -> holidays.listHolidays()),
                Route.of("POST", "/api/holidays", 201, this::addHoliday)
        );
    }

    private HolidayDto addHoliday(Request request) throws IOException {
        HolidayBody body = request.bodyAs(HolidayBody.class);
        return holidays.addHoliday(body.date(), body.name());
    }

    private record HolidayBody(LocalDate date, String name) {}
}
