package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;

public class ScheduleNotAssignedException extends DomainException {
    public ScheduleNotAssignedException(Person person, LocalDate date) {
        super("Person " + person.id() + " has no schedule assigned on " + date);
    }
}
