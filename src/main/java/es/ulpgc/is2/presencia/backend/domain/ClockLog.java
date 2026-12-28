package es.ulpgc.is2.presencia.backend.domain;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Clock events of one person in chronological order. Entries and exits always
 * alternate, starting with an entry.
 */
public final class ClockLog {
    private final String personId;
    private final List<ClockEvent> events;

    private ClockLog(String personId, List<ClockEvent> events) {
        this.personId = personId;
        this.events = events;
    }

    public static ClockLog emptyFor(String personId) {
        return new ClockLog(RequiredText.of(personId, "Clock log person id"), List.of());
    }

    /** Returns a new log with the event added, or fails if it is incoherent. */
    public ClockLog with(ClockEvent event) {
        requireSamePerson(event);
        requireAlternation(event);
        requireChronologicalOrder(event);
        List<ClockEvent> extended = new ArrayList<>(events);
        extended.add(event);
        return new ClockLog(personId, List.copyOf(extended));
    }

    public List<ClockEvent> events() {
        return events;
    }

    public Optional<ClockEvent> lastEvent() {
        return events.isEmpty() ? Optional.empty() : Optional.of(events.getLast());
    }

    public boolean isInside() {
        return lastEvent().map(ClockEvent::isEntry).orElse(false);
    }

    /** Pairs every entry with its exit; only the last session may be pending. */
    public List<WorkSession> sessions() {
        List<WorkSession> sessions = new ArrayList<>();
        for (int entry = 0; entry < events.size(); entry += 2) {
            sessions.add(sessionStartingAt(entry));
        }
        return List.copyOf(sessions);
    }

    public List<WorkSession> sessionsIn(Period period) {
        return sessions().stream().filter(session -> period.contains(session.date())).toList();
    }

    public Duration workedTimeIn(Period period) {
        return sessionsIn(period).stream()
                .map(WorkSession::duration)
                .reduce(Duration.ZERO, Duration::plus);
    }

    private WorkSession sessionStartingAt(int entry) {
        boolean hasExit = entry + 1 < events.size();
        return hasExit
                ? new WorkSession(events.get(entry).timestamp(), events.get(entry + 1).timestamp())
                : WorkSession.pendingSince(events.get(entry).timestamp());
    }

    private void requireSamePerson(ClockEvent event) {
        if (!event.personId().equals(personId)) {
            throw new IncoherentClockEventException("Clock event does not belong to person " + personId);
        }
    }

    private void requireAlternation(ClockEvent event) {
        if (event.isEntry() && isInside()) {
            throw new IncoherentClockEventException("Person " + personId + " has already clocked in");
        }
        if (!event.isEntry() && !isInside()) {
            throw new IncoherentClockEventException("Person " + personId + " cannot clock out without a previous entry");
        }
    }

    private void requireChronologicalOrder(ClockEvent event) {
        lastEvent().filter(last -> !event.timestamp().isAfter(last.timestamp())).ifPresent(last -> {
            throw new IncoherentClockEventException("Clock event must be later than " + last.timestamp());
        });
    }
}
