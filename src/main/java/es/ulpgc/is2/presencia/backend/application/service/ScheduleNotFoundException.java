package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.domain.DomainException;

public class ScheduleNotFoundException extends DomainException {
    public ScheduleNotFoundException(String scheduleId) {
        super("Schedule not found: " + scheduleId);
    }
}
