package es.ulpgc.is2.presencia.backend.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

/** Days of the week on which a weekly schedule applies. */
public record WorkingDays(Set<DayOfWeek> days) {

    public WorkingDays {
        if (days == null || days.isEmpty()) {
            throw new DomainException("At least one working day is required");
        }
        days = Set.copyOf(days);
    }

    public boolean includes(LocalDate date) {
        return days.contains(date.getDayOfWeek());
    }
}
