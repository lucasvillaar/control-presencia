package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** An entry or exit of a person. It is immutable: a mistake is fixed with a {@link ClockCorrection}. */
public record ClockEvent(String id, String personId, LocalDateTime timestamp, ClockType type, ClockOrigin origin) {

    public ClockEvent {
        id = RequiredText.of(id, "Clock event id");
        personId = RequiredText.of(personId, "Clock event person id");
        if (timestamp == null) {
            throw new DomainException("Clock event timestamp is required");
        }
        if (type == null) {
            throw new DomainException("Clock event type is required");
        }
        if (origin == null) {
            throw new DomainException("Clock event origin is required");
        }
        timestamp = timestamp.truncatedTo(ChronoUnit.SECONDS);
    }

    public boolean isEntry() {
        return type == ClockType.IN;
    }
}
