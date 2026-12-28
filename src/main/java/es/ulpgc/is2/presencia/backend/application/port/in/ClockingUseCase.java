package es.ulpgc.is2.presencia.backend.application.port.in;

import es.ulpgc.is2.presencia.backend.application.dto.ClockEventDto;

/** The time is never received from outside: the backend decides when the event happens. */
public interface ClockingUseCase {
    ClockEventDto clockIn(String personId);
    ClockEventDto clockOut(String personId);
}
