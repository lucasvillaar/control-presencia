package es.ulpgc.is2.presencia.backend.application.port.out;

import es.ulpgc.is2.presencia.backend.domain.Holiday;

import java.util.List;

public interface HolidayRepository {
    /** Adds a holiday. There is at most one per date. */
    void save(Holiday holiday);

    /** Returns every holiday in chronological order. */
    List<Holiday> findAll();
}
