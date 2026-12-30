package es.ulpgc.is2.presencia.backend.application.service;

public class ScheduleNotFoundException extends NotFoundException {
    public ScheduleNotFoundException(String scheduleId) {
        super("Schedule not found: " + scheduleId);
    }
}
