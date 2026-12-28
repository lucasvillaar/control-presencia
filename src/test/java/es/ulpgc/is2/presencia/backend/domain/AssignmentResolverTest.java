package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AssignmentResolverTest {
    private static final LocalDate JANUARY_1 = LocalDate.of(2026, 1, 1);
    private static final LocalDate JANUARY_15 = LocalDate.of(2026, 1, 15);
    private static final Person PERSON = new Person("P001", "Persona Uno", "Hospital");
    private static final Assignee PERSONAL = new Assignee.Individual("P001");
    private static final Assignee TEAM = new Assignee.Team("Hospital");

    @Test
    void usesTheTeamAssignmentWhenThereIsNoPersonalOne() {
        ScheduleAssignment team = assignment("A1", TEAM, Period.startingOn(JANUARY_1));

        assertEquals(team, resolve(JANUARY_15, team));
    }

    @Test
    void prefersThePersonalAssignmentEvenIfTheTeamOneIsNewer() {
        ScheduleAssignment personal = assignment("A1", PERSONAL, Period.startingOn(JANUARY_1));
        ScheduleAssignment team = assignment("A2", TEAM, Period.startingOn(JANUARY_15));

        assertEquals(personal, resolve(JANUARY_15, team, personal));
    }

    @Test
    void returnsToThePreviousAssignmentWhenATemporaryOneEnds() {
        ScheduleAssignment usual = assignment("A1", PERSONAL, Period.startingOn(JANUARY_1));
        ScheduleAssignment temporary = assignment("A2", PERSONAL, new Period(JANUARY_15, JANUARY_15.plusDays(6)));

        assertEquals(usual, resolve(JANUARY_15.minusDays(1), usual, temporary));
        assertEquals(temporary, resolve(JANUARY_15, usual, temporary));
        assertEquals(usual, resolve(JANUARY_15.plusDays(7), usual, temporary));
    }

    @Test
    void failsWhenNoAssignmentApplies() {
        ScheduleAssignment team = assignment("A1", TEAM, Period.startingOn(JANUARY_15));

        assertThrows(ScheduleNotAssignedException.class, () -> resolve(JANUARY_15));
        assertThrows(ScheduleNotAssignedException.class, () -> resolve(JANUARY_15.minusDays(1), team));
    }

    @Test
    void failsWhenTwoAssignmentsHaveTheSamePrecedence() {
        ScheduleAssignment first = assignment("A1", TEAM, Period.startingOn(JANUARY_1));
        ScheduleAssignment second = assignment("A2", TEAM, Period.startingOn(JANUARY_1));

        assertThrows(DomainException.class, () -> resolve(JANUARY_15, first, second));
    }

    private static ScheduleAssignment resolve(LocalDate date, ScheduleAssignment... assignments) {
        return new AssignmentResolver(List.of(assignments)).resolve(PERSON, date);
    }

    private static ScheduleAssignment assignment(String id, Assignee assignee, Period period) {
        return new ScheduleAssignment(id, "H-" + id, assignee, period);
    }
}
