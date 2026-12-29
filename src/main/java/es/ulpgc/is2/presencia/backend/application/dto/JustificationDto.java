package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.Justification;

public record JustificationDto(String id, String reason, String author, String recordedAt) {

    public static JustificationDto fromDomain(Justification justification) {
        return new JustificationDto(
                justification.id(),
                justification.reason(),
                justification.author(),
                justification.recordedAt().toString()
        );
    }
}
