package es.ulpgc.is2.presencia.backend.application.port.in;

import es.ulpgc.is2.presencia.backend.application.dto.ClockCorrectionDto;
import es.ulpgc.is2.presencia.backend.application.dto.CorrectionRequest;

import java.util.List;

public interface ClockCorrectionUseCase {
    ClockCorrectionDto correct(CorrectionRequest request);
    List<ClockCorrectionDto> correctionsOf(String personId);
}
