package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.domain.DomainException;
import es.ulpgc.is2.presencia.backend.domain.IncidentType;

import java.time.LocalDateTime;

public class IncidentNotFoundException extends DomainException {
    public IncidentNotFoundException(IncidentType type, LocalDateTime slotStart) {
        super("Incident not found: " + type + " in the slot starting at " + slotStart);
    }
}
