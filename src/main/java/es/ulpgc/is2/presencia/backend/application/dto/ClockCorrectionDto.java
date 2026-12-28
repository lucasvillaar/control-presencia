package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.ClockCorrection;

import java.util.List;

public record ClockCorrectionDto(
        String id,
        String personId,
        List<ClockEventDto> voided,
        List<ClockEventDto> added,
        String reason,
        String author,
        String recordedAt
) {
    public static ClockCorrectionDto fromDomain(ClockCorrection correction) {
        return new ClockCorrectionDto(
                correction.id(),
                correction.personId(),
                correction.voided().stream().map(ClockEventDto::fromDomain).toList(),
                correction.added().stream().map(ClockEventDto::fromDomain).toList(),
                correction.reason(),
                correction.author(),
                correction.recordedAt().toString()
        );
    }
}
