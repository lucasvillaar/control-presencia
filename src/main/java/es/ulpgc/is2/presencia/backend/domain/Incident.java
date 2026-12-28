package es.ulpgc.is2.presencia.backend.domain;

import java.time.Duration;
import java.time.LocalDateTime;

/** A breach of the slot that starts at the given time, and how long it amounts to. */
public record Incident(IncidentType type, LocalDateTime slotStart, Duration deviation) {
}
