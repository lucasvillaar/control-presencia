package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.port.out.ClockCorrectionRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.ClockEventRepository;
import es.ulpgc.is2.presencia.backend.domain.ClockCorrection;
import es.ulpgc.is2.presencia.backend.domain.ClockEvent;
import es.ulpgc.is2.presencia.backend.domain.ClockLog;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Saves whatever it receives, so that a check missing in the service is noticed. */
class FakeClockStorage implements ClockEventRepository, ClockCorrectionRepository {
    private final List<ClockEvent> events = new CopyOnWriteArrayList<>();
    private final List<ClockCorrection> corrections = new CopyOnWriteArrayList<>();

    @Override
    public void save(ClockEvent event) {
        events.add(event);
    }

    @Override
    public void save(ClockCorrection correction) {
        corrections.add(correction);
        events.removeAll(correction.voided());
        events.addAll(correction.added());
        events.sort(Comparator.comparing(ClockEvent::timestamp));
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

    @Override
    public List<ClockCorrection> findByPerson(String personId) {
        return corrections.stream()
                .filter(correction -> correction.personId().equals(personId))
                .toList();
    }
}
