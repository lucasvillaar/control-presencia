package es.ulpgc.is2.presencia.backend.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Time between an entry and its exit. A null end means the exit is pending. A
 * session crossing midnight belongs to the day it starts.
 */
public record WorkSession(LocalDateTime start, LocalDateTime end) {

    public WorkSession {
        if (start == null) {
            throw new DomainException("Work session start is required");
        }
        if (end != null && !end.isAfter(start)) {
            throw new DomainException("Work session must end after it starts");
        }
    }

    public static WorkSession pendingSince(LocalDateTime start) {
        return new WorkSession(start, null);
    }

    public boolean isPending() {
        return end == null;
    }

    public LocalDate date() {
        return start.toLocalDate();
    }

    /** A pending session adds no time until its exit is recorded. */
    public Duration duration() {
        return isPending() ? Duration.ZERO : Duration.between(start, end);
    }
}
