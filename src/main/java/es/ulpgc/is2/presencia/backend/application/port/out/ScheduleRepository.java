package es.ulpgc.is2.presencia.backend.application.port.out;

import es.ulpgc.is2.presencia.backend.domain.Schedule;

import java.util.List;
import java.util.Optional;

public interface ScheduleRepository {
    /** Adds a new schedule. A saved one never changes, so past days keep their evaluation. */
    void save(Schedule schedule);
    Optional<Schedule> findById(String scheduleId);
    List<Schedule> findAll();
}
