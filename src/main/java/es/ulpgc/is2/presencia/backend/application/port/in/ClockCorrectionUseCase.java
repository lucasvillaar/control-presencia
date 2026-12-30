package es.ulpgc.is2.presencia.backend.application.port.in;

import es.ulpgc.is2.presencia.backend.application.dto.ClockCorrectionDto;
import es.ulpgc.is2.presencia.backend.application.dto.ClockEventDto;
import es.ulpgc.is2.presencia.backend.application.dto.CorrectionRequest;

import java.util.List;

public interface ClockCorrectionUseCase {
    ClockCorrectionDto correct(CorrectionRequest request);
    List<ClockCorrectionDto> correctionsOf(String personId);

    /** Returns the events in force, which are the ones a correction can void. */
    List<ClockEventDto> eventsOf(String personId);
}
