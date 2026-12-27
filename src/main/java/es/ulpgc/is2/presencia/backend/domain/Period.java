package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;

/** Range of dates including both ends. A null end means it has no end date yet. */
public record Period(LocalDate start, LocalDate end) {

    public Period {
        if (start == null) {
            throw new DomainException("Period start is required");
        }
        if (end != null && end.isBefore(start)) {
            throw new DomainException("Period end cannot be before its start");
        }
    }

    public static Period startingOn(LocalDate start) {
        return new Period(start, null);
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(start) && (end == null || !date.isAfter(end));
    }
}
