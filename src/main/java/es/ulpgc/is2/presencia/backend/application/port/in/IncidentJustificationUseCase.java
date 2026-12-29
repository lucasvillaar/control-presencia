package es.ulpgc.is2.presencia.backend.application.port.in;

import es.ulpgc.is2.presencia.backend.application.dto.IncidentDto;
import es.ulpgc.is2.presencia.backend.application.dto.JustificationRequest;

public interface IncidentJustificationUseCase {
    /** Returns the incident with all its justifications, including the new one. */
    IncidentDto justify(JustificationRequest request);
}
