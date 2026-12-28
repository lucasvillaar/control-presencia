package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.AssignmentCancellation;

public record AssignmentCancellationDto(AssignmentDto assignment, String reason, String author, String recordedAt) {

    public static AssignmentCancellationDto fromDomain(AssignmentCancellation cancellation) {
        return new AssignmentCancellationDto(
                AssignmentDto.fromDomain(cancellation.assignment()),
                cancellation.reason(),
                cancellation.author(),
                cancellation.recordedAt().toString()
        );
    }
}
