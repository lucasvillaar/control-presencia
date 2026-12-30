package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.application.dto.ClockCorrectionDto;
import es.ulpgc.is2.presencia.backend.application.dto.ClockEventDto;
import es.ulpgc.is2.presencia.backend.application.dto.CorrectionRequest;
import es.ulpgc.is2.presencia.backend.application.port.in.ClockCorrectionUseCase;
import es.ulpgc.is2.presencia.backend.application.port.in.ClockingUseCase;
import es.ulpgc.is2.presencia.backend.application.port.out.ClockCorrectionRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.ClockEventRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.PersonRepository;
import es.ulpgc.is2.presencia.backend.domain.ClockCorrection;
import es.ulpgc.is2.presencia.backend.domain.ClockEvent;
import es.ulpgc.is2.presencia.backend.domain.ClockLog;
import es.ulpgc.is2.presencia.backend.domain.ClockOrigin;
import es.ulpgc.is2.presencia.backend.domain.ClockType;
import es.ulpgc.is2.presencia.backend.domain.Person;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Checking the log and saving the change run in mutual exclusion: two
 * simultaneous requests cannot record the same entry twice, nor can a
 * correction be mixed with a new event. That is why both use cases live here.
 */
public class ClockingService implements ClockingUseCase, ClockCorrectionUseCase {
    private final PersonRepository personRepository;
    private final ClockEventRepository clockEventRepository;
    private final ClockCorrectionRepository correctionRepository;
    private final Clock clock;

    public ClockingService(PersonRepository personRepository, ClockEventRepository clockEventRepository,
                           ClockCorrectionRepository correctionRepository, Clock clock) {
        this.personRepository = Objects.requireNonNull(personRepository, "PersonRepository cannot be null");
        this.clockEventRepository = Objects.requireNonNull(clockEventRepository, "ClockEventRepository cannot be null");
        this.correctionRepository = Objects.requireNonNull(correctionRepository, "ClockCorrectionRepository cannot be null");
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

    @Override
    public synchronized ClockCorrectionDto correct(CorrectionRequest request) {
        Person person = findPersonOrThrow(request.personId());
        ClockLog log = clockEventRepository.findLogOf(person.id());
        ClockCorrection correction = new ClockCorrection(
                newId(),
                person.id(),
                request.voidedEventIds().stream().distinct().map(log::eventWithId).toList(),
                request.addedEvents().stream().map(event -> manualEvent(person, event)).toList(),
                request.reason(),
                request.author(),
                LocalDateTime.now(clock));
        requireCoherent(log, correction);
        correctionRepository.save(correction);
        return ClockCorrectionDto.fromDomain(correction);
    }

    @Override
    public synchronized List<ClockCorrectionDto> correctionsOf(String personId) {
        Person person = findPersonOrThrow(personId);
        return correctionRepository.findByPerson(person.id()).stream()
                .map(ClockCorrectionDto::fromDomain)
                .toList();
    }

    @Override
    public synchronized List<ClockEventDto> eventsOf(String personId) {
        Person person = findPersonOrThrow(personId);
        return clockEventRepository.findLogOf(person.id()).events().stream()
                .map(ClockEventDto::fromDomain)
                .toList();
    }

    private ClockEventDto register(String personId, ClockType type) {
        Person person = findPersonOrThrow(personId);
        ClockEvent event = new ClockEvent(newId(), person.id(), LocalDateTime.now(clock), type, ClockOrigin.CLOCK_APP);
        requireCoherent(clockEventRepository.findLogOf(person.id()), event);
        clockEventRepository.save(event);
        return ClockEventDto.fromDomain(event);
    }

    private static ClockEvent manualEvent(Person person, CorrectionRequest.NewEvent event) {
        return new ClockEvent(newId(), person.id(), event.timestamp(), event.type(), ClockOrigin.MANUAL_CORRECTION);
    }

    private static void requireCoherent(ClockLog log, ClockEvent event) {
        log.with(event);
    }

    private static void requireCoherent(ClockLog log, ClockCorrection correction) {
        log.correctedWith(correction);
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }

    private Person findPersonOrThrow(String personId) {
        return personRepository.findById(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
    }
}
