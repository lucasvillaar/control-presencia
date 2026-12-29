package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Explains an incident of a person: why it happened, who accepted it and when.
 * It refers to the incident by its type and slot, and never replaces it.
 */
public record Justification(String id, String personId, IncidentType type, LocalDateTime slotStart,
                            String reason, String author, LocalDateTime recordedAt) {

    public Justification {
        id = RequiredText.of(id, "Justification id");
        personId = RequiredText.of(personId, "Justified person id");
        reason = RequiredText.of(reason, "Justification reason");
        author = RequiredText.of(author, "Justification author");
        if (type == null || slotStart == null) {
            throw new DomainException("Justified incident type and slot are required");
        }
        if (recordedAt == null) {
            throw new DomainException("Justification date is required");
        }
        recordedAt = recordedAt.truncatedTo(ChronoUnit.SECONDS);
    }

    public boolean explains(String otherPersonId, Incident incident) {
        return personId.equals(otherPersonId)
                && type == incident.type()
                && slotStart.equals(incident.slotStart());
    }
}
