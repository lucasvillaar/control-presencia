package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.port.out.ClockEventRepository;
import es.ulpgc.is2.presencia.backend.domain.ClockEvent;
import es.ulpgc.is2.presencia.backend.domain.ClockLog;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Saves whatever it receives, so that a check missing in the service is noticed. */
class FakeClockEventRepository implements ClockEventRepository {
    private final List<ClockEvent> events = new CopyOnWriteArrayList<>();

    @Override
    public void save(ClockEvent event) {
        events.add(event);
    }

    @Override
    public ClockLog findLogOf(String personId) {
        ClockLog log = ClockLog.emptyFor(personId);
        for (ClockEvent event : events) {
            if (event.personId().equals(personId)) {
                log = log.with(event);
            }
        }
        return log;
    }
}
