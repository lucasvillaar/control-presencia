package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.port.out.HolidayRepository;
import es.ulpgc.is2.presencia.backend.domain.Holiday;

import java.util.ArrayList;
import java.util.List;

class FakeHolidayRepository implements HolidayRepository {
    private final List<Holiday> holidays = new ArrayList<>();

    @Override
    public void save(Holiday holiday) {
        holidays.add(holiday);
    }

    @Override
    public List<Holiday> findAll() {
        return List.copyOf(holidays);
    }
}
