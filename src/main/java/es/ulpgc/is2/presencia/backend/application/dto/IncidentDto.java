package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.ReviewedIncident;

import java.util.List;

public record IncidentDto(
        String type,
        String slotStart,
        long deviationSeconds,
        boolean justified,
        List<JustificationDto> justifications
) {
    public static IncidentDto fromDomain(ReviewedIncident reviewed) {
        return new IncidentDto(
                reviewed.incident().type().name(),
                reviewed.incident().slotStart().toString(),
                reviewed.incident().deviation().toSeconds(),
                reviewed.isJustified(),
                reviewed.justifications().stream().map(JustificationDto::fromDomain).toList()
        );
    }
}
