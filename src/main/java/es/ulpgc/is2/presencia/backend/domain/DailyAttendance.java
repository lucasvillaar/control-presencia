package es.ulpgc.is2.presencia.backend.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/** Result of a day: the sessions started on it and the incidents found in its slots. */
public record DailyAttendance(LocalDate date, Duration expected, List<WorkSession> sessions, List<Incident> incidents) {

    public DailyAttendance {
        sessions = List.copyOf(sessions);
        incidents = List.copyOf(incidents);
    }

    public Duration worked() {
        return sessions.stream().map(WorkSession::duration).reduce(Duration.ZERO, Duration::plus);
    }

    /** Positive when more time than expected was worked. */
    public Duration balance() {
        return worked().minus(expected);
    }

    /** Incidents prevail over presence, starting with the ones that need a correction. */
    public AttendanceStatus status() {
        if (has(IncidentType.PENDING_EXIT)) return AttendanceStatus.PENDING_EXIT;
        if (has(IncidentType.ABSENCE)) return sessions.isEmpty() ? AttendanceStatus.ABSENT : AttendanceStatus.PARTIAL_ABSENCE;
        if (has(IncidentType.LATE_ARRIVAL)) return AttendanceStatus.LATE;
        if (has(IncidentType.EARLY_DEPARTURE)) return AttendanceStatus.EARLY_DEPARTURE;
        return statusWithoutIncidents();
    }

    private AttendanceStatus statusWithoutIncidents() {
        if (!sessions.isEmpty()) {
            return sessions.getLast().isPending() ? AttendanceStatus.PRESENT : AttendanceStatus.CLOCKED_OUT;
        }
        return expected.isZero() ? AttendanceStatus.DAY_OFF : AttendanceStatus.NOT_STARTED;
    }

    private boolean has(IncidentType type) {
        return incidents.stream().anyMatch(incident -> incident.type() == type);
    }
}
