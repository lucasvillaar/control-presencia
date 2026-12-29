package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Fixes the clock log of a person: some events are voided and others are added
 * as a single change. It keeps the voided events, who corrected them and why.
 */
public record ClockCorrection(String id, String personId, List<ClockEvent> voided, List<ClockEvent> added,
                              String reason, String author, LocalDateTime recordedAt) {

    public ClockCorrection {
        id = RequiredText.of(id, "Correction id");
        personId = RequiredText.of(personId, "Corrected person id");
        reason = RequiredText.of(reason, "Correction reason");
        author = RequiredText.of(author, "Correction author");
        if (recordedAt == null) {
            throw new DomainException("Correction date is required");
        }
        recordedAt = recordedAt.truncatedTo(ChronoUnit.SECONDS);
        voided = List.copyOf(voided);
        added = List.copyOf(added);
        if (voided.isEmpty() && added.isEmpty()) {
            throw new DomainException("A correction must void or add at least one clock event");
        }
        for (ClockEvent event : added) {
            requireManual(event);
            requireNotInTheFuture(event, recordedAt);
        }
    }

    private static void requireManual(ClockEvent event) {
        if (event.origin() != ClockOrigin.MANUAL_CORRECTION) {
            throw new DomainException("Events added by a correction must be marked as manual");
        }
    }

    private static void requireNotInTheFuture(ClockEvent event, LocalDateTime recordedAt) {
        if (event.timestamp().isAfter(recordedAt)) {
            throw new DomainException("A correction cannot add an event in the future: " + event.timestamp());
        }
    }
}
