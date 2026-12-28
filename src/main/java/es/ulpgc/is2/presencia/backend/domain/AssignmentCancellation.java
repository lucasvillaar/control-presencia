package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Withdraws an assignment made by mistake, as if it had never applied. It keeps
 * the assignment, who cancelled it and why.
 */
public record AssignmentCancellation(ScheduleAssignment assignment, String reason, String author, LocalDateTime recordedAt) {

    public AssignmentCancellation {
        if (assignment == null) {
            throw new DomainException("Cancelled assignment is required");
        }
        reason = RequiredText.of(reason, "Cancellation reason");
        author = RequiredText.of(author, "Cancellation author");
        if (recordedAt == null) {
            throw new DomainException("Cancellation date is required");
        }
        recordedAt = recordedAt.truncatedTo(ChronoUnit.SECONDS);
    }
}
