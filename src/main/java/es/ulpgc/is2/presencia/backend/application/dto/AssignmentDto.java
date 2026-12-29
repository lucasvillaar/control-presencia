package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.Assignee;
import es.ulpgc.is2.presencia.backend.domain.ScheduleAssignment;

/** Either the person or the team is null. A null end means it has no end date yet. */
public record AssignmentDto(String id, String scheduleId, String personId, String team, String start, String end) {

    public static AssignmentDto fromDomain(ScheduleAssignment assignment) {
        return new AssignmentDto(
                assignment.id(),
                assignment.scheduleId(),
                assignment.assignee() instanceof Assignee.Individual individual ? individual.personId() : null,
                assignment.assignee() instanceof Assignee.Team team ? team.name() : null,
                assignment.period().start().toString(),
                assignment.period().end() != null ? assignment.period().end().toString() : null
        );
    }
}
