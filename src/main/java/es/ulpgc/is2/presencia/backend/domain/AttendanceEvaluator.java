package es.ulpgc.is2.presencia.backend.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Compares the clock events of a person with the slots expected on a date. It
 * only knows the Schedule contract, so it works for every type of schedule.
 */
public class AttendanceEvaluator {
    /** Beyond this time a pending session is a forgotten exit, not presence in a later slot. */
    private static final Duration PENDING_SESSION_LIMIT = Duration.ofHours(12);

    private final Duration tolerance;

    public AttendanceEvaluator(Duration tolerance) {
        if (tolerance == null || tolerance.isNegative()) {
            throw new DomainException("Tolerance cannot be negative");
        }
        this.tolerance = tolerance;
    }

    public DailyAttendance evaluate(Schedule schedule, ClockLog log, LocalDate date, LocalDateTime now) {
        List<TimeSlot> slots = schedule.slotsOn(date);
        Duration expected = slots.stream().map(TimeSlot::duration).reduce(Duration.ZERO, Duration::plus);
        return new DailyAttendance(date, expected, log.workedTimeIn(new Period(date, date)),
                incidentsOf(slots, log.sessions(), date, now));
    }

    private List<Incident> incidentsOf(List<TimeSlot> slots, List<WorkSession> sessions, LocalDate date, LocalDateTime now) {
        List<Incident> incidents = new ArrayList<>();
        boolean pendingExitReported = false;
        for (TimeSlot slot : slots) {
            ExpectedSlot expected = new ExpectedSlot(slot.startOn(date), slot.endOn(date));
            List<WorkSession> attended = sessions.stream()
                    .filter(session -> expected.isAttendedBy(session, now))
                    .toList();
            arrivalIncident(expected, attended, now).ifPresent(incidents::add);
            Optional<Incident> departure = departureIncident(expected, attended, now);
            boolean isPendingExit = departure.map(Incident::type).filter(IncidentType.PENDING_EXIT::equals).isPresent();
            if (!isPendingExit || !pendingExitReported) {
                departure.ifPresent(incidents::add);
            }
            pendingExitReported |= isPendingExit;
        }
        return incidents;
    }

    private Optional<Incident> arrivalIncident(ExpectedSlot slot, List<WorkSession> attended, LocalDateTime now) {
        if (attended.isEmpty() && !now.isBefore(slot.end())) {
            return Optional.of(new Incident(IncidentType.ABSENCE, slot.start(), Duration.between(slot.start(), slot.end())));
        }
        LocalDateTime arrival = attended.isEmpty() ? now : attended.getFirst().start();
        return incidentIfExceeded(IncidentType.LATE_ARRIVAL, slot, slot.start(), arrival);
    }

    private Optional<Incident> departureIncident(ExpectedSlot slot, List<WorkSession> attended, LocalDateTime now) {
        if (attended.isEmpty() || now.isBefore(slot.end())) {
            return Optional.empty();
        }
        WorkSession last = attended.getLast();
        return last.isPending()
                ? incidentIfExceeded(IncidentType.PENDING_EXIT, slot, slot.end(), now)
                : incidentIfExceeded(IncidentType.EARLY_DEPARTURE, slot, last.end(), slot.end());
    }

    private Optional<Incident> incidentIfExceeded(IncidentType type, ExpectedSlot slot, LocalDateTime from, LocalDateTime to) {
        Duration deviation = Duration.between(from, to);
        return deviation.compareTo(tolerance) > 0
                ? Optional.of(new Incident(type, slot.start(), deviation))
                : Optional.empty();
    }

    private record ExpectedSlot(LocalDateTime start, LocalDateTime end) {

        boolean isAttendedBy(WorkSession session, LocalDateTime now) {
            if (session.isPending() && session.start().isBefore(start.minus(PENDING_SESSION_LIMIT))) {
                return false;
            }
            LocalDateTime sessionEnd = session.isPending() ? now : session.end();
            return session.start().isBefore(end) && sessionEnd.isAfter(start);
        }
    }
}
