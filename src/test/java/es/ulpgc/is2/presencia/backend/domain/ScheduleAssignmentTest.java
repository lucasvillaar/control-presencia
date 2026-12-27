package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleAssignmentTest {
    private static final LocalDate DAY = LocalDate.of(2026, 1, 15);
    private static final Period JANUARY = new Period(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
    private static final Person ONE = new Person("P001", "Persona Uno", "Hospital");
    private static final Person TWO = new Person("P002", "Persona Dos", "Hospital");
    private static final Person OTHER = new Person("P003", "Persona Tres", "Oficina");

    @Test
    void appliesOnlyToTheAssignedPerson() {
        ScheduleAssignment assignment = assignTo(new Assignee.Individual("P001"));

        assertTrue(assignment.appliesTo(ONE, DAY));
        assertFalse(assignment.appliesTo(TWO, DAY));
    }

    @Test
    void appliesToEveryoneInTheAssignedTeam() {
        ScheduleAssignment assignment = assignTo(new Assignee.Team("Hospital"));

        assertTrue(assignment.appliesTo(ONE, DAY));
        assertTrue(assignment.appliesTo(TWO, DAY));
        assertFalse(assignment.appliesTo(OTHER, DAY));
    }

    @Test
    void doesNotApplyOutsideThePeriod() {
        ScheduleAssignment assignment = assignTo(new Assignee.Individual("P001"));

        assertFalse(assignment.appliesTo(ONE, LocalDate.of(2025, 12, 31)));
        assertFalse(assignment.appliesTo(ONE, LocalDate.of(2026, 2, 1)));
    }

    @Test
    void rejectsIncompleteData() {
        Assignee team = new Assignee.Team("Hospital");

        assertThrows(DomainException.class, () -> new ScheduleAssignment(null, "H3", team, JANUARY));
        assertThrows(DomainException.class, () -> new ScheduleAssignment("A1", " ", team, JANUARY));
        assertThrows(DomainException.class, () -> new ScheduleAssignment("A1", "H3", null, JANUARY));
        assertThrows(DomainException.class, () -> new ScheduleAssignment("A1", "H3", team, null));
        assertThrows(DomainException.class, () -> new Assignee.Individual(" "));
        assertThrows(DomainException.class, () -> new Assignee.Team(null));
    }

    private static ScheduleAssignment assignTo(Assignee assignee) {
        return new ScheduleAssignment("A1", "H3", assignee, JANUARY);
    }
}
