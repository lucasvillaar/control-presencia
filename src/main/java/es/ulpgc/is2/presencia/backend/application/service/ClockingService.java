package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.application.dto.ClockEventDto;
import es.ulpgc.is2.presencia.backend.application.port.in.ClockingUseCase;
import es.ulpgc.is2.presencia.backend.application.port.out.ClockEventRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.PersonRepository;
import es.ulpgc.is2.presencia.backend.domain.ClockEvent;
import es.ulpgc.is2.presencia.backend.domain.ClockOrigin;
import es.ulpgc.is2.presencia.backend.domain.ClockType;
import es.ulpgc.is2.presencia.backend.domain.Person;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Checking the log and saving the event run in mutual exclusion: two
 * simultaneous requests cannot record the same entry twice.
 */
public class ClockingService implements ClockingUseCase {
    private final PersonRepository personRepository;
    private final ClockEventRepository clockEventRepository;
    private final Clock clock;

    public ClockingService(PersonRepository personRepository, ClockEventRepository clockEventRepository, Clock clock) {
        this.personRepository = Objects.requireNonNull(personRepository, "PersonRepository cannot be null");
        this.clockEventRepository = Objects.requireNonNull(clockEventRepository, "ClockEventRepository cannot be null");
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null");
    }

    @Override
    public synchronized ClockEventDto clockIn(String personId) {
        return register(personId, ClockType.IN);
    }

    @Override
    public synchronized ClockEventDto clockOut(String personId) {
        return register(personId, ClockType.OUT);
    }

    private ClockEventDto register(String personId, ClockType type) {
        Person person = findPersonOrThrow(personId);
        ClockEvent event = new ClockEvent(
                UUID.randomUUID().toString(), person.id(), LocalDateTime.now(clock), type, ClockOrigin.CLOCK_APP);
        requireCoherent(event);
        clockEventRepository.save(event);
        return ClockEventDto.fromDomain(event);
    }

    private void requireCoherent(ClockEvent event) {
        clockEventRepository.findLogOf(event.personId()).with(event);
    }

    private Person findPersonOrThrow(String personId) {
        return personRepository.findById(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
    }
}
