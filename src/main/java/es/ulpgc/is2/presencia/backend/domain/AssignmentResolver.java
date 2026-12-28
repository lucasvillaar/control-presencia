package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Chooses the assignment in force for a person on a date. A personal assignment
 * prevails over the one of the team and, between equals, the latest to start.
 */
public class AssignmentResolver {
    private static final Comparator<ScheduleAssignment> PRECEDENCE = Comparator
            .comparingInt((ScheduleAssignment assignment) -> assignment.assignee().specificity())
            .thenComparing(assignment -> assignment.period().start());

    private final List<ScheduleAssignment> assignments;

    public AssignmentResolver(List<ScheduleAssignment> assignments) {
        this.assignments = List.copyOf(assignments);
    }

    public ScheduleAssignment resolve(Person person, LocalDate date) {
        List<ScheduleAssignment> candidates = assignments.stream()
                .filter(assignment -> assignment.appliesTo(person, date))
                .sorted(PRECEDENCE.reversed())
                .toList();
        if (candidates.isEmpty()) {
            throw new ScheduleNotAssignedException(person, date);
        }
        requireSingleWinner(candidates, person, date);
        return candidates.getFirst();
    }

    private static void requireSingleWinner(List<ScheduleAssignment> candidates, Person person, LocalDate date) {
        if (candidates.size() > 1 && PRECEDENCE.compare(candidates.get(0), candidates.get(1)) == 0) {
            throw new DomainException("Person " + person.id() + " has conflicting schedules on " + date);
        }
    }
}
