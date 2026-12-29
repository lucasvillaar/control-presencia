package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.ClockType;

import java.time.LocalDateTime;
import java.util.List;

/** Changing the time of an event means voiding it and adding the right one. */
public record CorrectionRequest(
        String personId,
        List<String> voidedEventIds,
        List<NewEvent> addedEvents,
        String reason,
        String author
) {
    public CorrectionRequest {
        voidedEventIds = voidedEventIds == null ? List.of() : List.copyOf(voidedEventIds);
        addedEvents = addedEvents == null ? List.of() : List.copyOf(addedEvents);
    }

    public record NewEvent(ClockType type, LocalDateTime timestamp) {}
}
