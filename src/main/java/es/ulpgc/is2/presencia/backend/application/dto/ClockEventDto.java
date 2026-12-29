package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.ClockEvent;

public record ClockEventDto(String id, String personId, String timestamp, String type, String origin) {

    public static ClockEventDto fromDomain(ClockEvent event) {
        return new ClockEventDto(
                event.id(),
                event.personId(),
                event.timestamp().toString(),
                event.type().name(),
                event.origin().name()
        );
    }
}
