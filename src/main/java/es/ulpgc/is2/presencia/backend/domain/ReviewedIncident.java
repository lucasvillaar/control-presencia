package es.ulpgc.is2.presencia.backend.domain;

import java.util.Comparator;
import java.util.List;

/** An incident with every justification recorded for it, from the oldest to the latest. */
public record ReviewedIncident(Incident incident, List<Justification> justifications) {

    public ReviewedIncident {
        justifications = List.copyOf(justifications);
    }

    public static ReviewedIncident of(String personId, Incident incident, List<Justification> recorded) {
        return new ReviewedIncident(incident, recorded.stream()
                .filter(justification -> justification.explains(personId, incident))
                .sorted(Comparator.comparing(Justification::recordedAt))
                .toList());
    }

    public boolean isJustified() {
        return !justifications.isEmpty();
    }
}
