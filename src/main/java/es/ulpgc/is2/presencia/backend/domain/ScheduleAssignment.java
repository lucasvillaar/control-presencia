package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;

public record ScheduleAssignment(String id, String scheduleId, Assignee assignee, Period period) {

    public ScheduleAssignment {
        id = RequiredText.of(id, "Assignment id");
        scheduleId = RequiredText.of(scheduleId, "Assigned schedule id");
        if (assignee == null) {
            throw new DomainException("Assignee is required");
        }
        if (period == null) {
            throw new DomainException("Assignment period is required");
        }
    }

    /** Neither would prevail over the other: same assignee and same first day. */
    public boolean conflictsWith(ScheduleAssignment other) {
        return assignee.equals(other.assignee) && period.start().equals(other.period.start());
    }

    public boolean appliesTo(Person person, LocalDate date) {
        return assignee.includes(person) && period.contains(date);
    }
}
