package es.ulpgc.is2.presencia.backend.application.port.out;

import es.ulpgc.is2.presencia.backend.domain.ClockEvent;
import es.ulpgc.is2.presencia.backend.domain.ClockLog;

public interface ClockEventRepository {
    void save(ClockEvent event);

    /**
     * Returns the events in force, that is, without the voided ones. The log is
     * empty when the person has not clocked in yet.
     */
    ClockLog findLogOf(String personId);
}
