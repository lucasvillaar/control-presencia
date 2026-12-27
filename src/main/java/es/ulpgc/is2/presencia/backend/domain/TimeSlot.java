package es.ulpgc.is2.presencia.backend.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * A stretch of working time. When the end is not after the start, the slot
 * finishes on the following day, so equal times describe a 24 hour slot.
 */
public record TimeSlot(LocalTime start, LocalTime end) {

    public TimeSlot {
        if (start == null || end == null) {
            throw new DomainException("Time slot start and end are required");
        }
    }

    public boolean crossesMidnight() {
        return !end.isAfter(start);
    }

    public LocalDateTime startOn(LocalDate date) {
        return date.atTime(start);
    }

    public LocalDateTime endOn(LocalDate date) {
        return (crossesMidnight() ? date.plusDays(1) : date).atTime(end);
    }

    public Duration duration() {
        Duration difference = Duration.between(start, end);
        return crossesMidnight() ? difference.plusDays(1) : difference;
    }
}
