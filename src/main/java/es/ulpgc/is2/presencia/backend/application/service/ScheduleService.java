package es.ulpgc.is2.presencia.backend.application.service;

import es.ulpgc.is2.presencia.backend.application.dto.AssignmentCancellationDto;
import es.ulpgc.is2.presencia.backend.application.dto.AssignmentDto;
import es.ulpgc.is2.presencia.backend.application.dto.AssignmentRequest;
import es.ulpgc.is2.presencia.backend.application.dto.NewSchedule;
import es.ulpgc.is2.presencia.backend.application.dto.ScheduleDto;
import es.ulpgc.is2.presencia.backend.application.port.in.ScheduleAssignmentUseCase;
import es.ulpgc.is2.presencia.backend.application.port.in.ScheduleManagementUseCase;
import es.ulpgc.is2.presencia.backend.application.port.out.PersonRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleAssignmentRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleRepository;
import es.ulpgc.is2.presencia.backend.domain.Assignee;
import es.ulpgc.is2.presencia.backend.domain.AssignmentCancellation;
import es.ulpgc.is2.presencia.backend.domain.DomainException;
import es.ulpgc.is2.presencia.backend.domain.Schedule;
import es.ulpgc.is2.presencia.backend.domain.ScheduleAssignment;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Changes to the assignments run in mutual exclusion, so that two simultaneous
 * requests cannot leave a person with two schedules of the same priority.
 */
public class ScheduleService implements ScheduleManagementUseCase, ScheduleAssignmentUseCase {
    private final ScheduleRepository scheduleRepository;
    private final ScheduleAssignmentRepository assignmentRepository;
    private final PersonRepository personRepository;
    private final Clock clock;

    public ScheduleService(ScheduleRepository scheduleRepository, ScheduleAssignmentRepository assignmentRepository,
                           PersonRepository personRepository, Clock clock) {
        this.scheduleRepository = Objects.requireNonNull(scheduleRepository, "ScheduleRepository cannot be null");
        this.assignmentRepository = Objects.requireNonNull(assignmentRepository, "ScheduleAssignmentRepository cannot be null");
        this.personRepository = Objects.requireNonNull(personRepository, "PersonRepository cannot be null");
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null");
    }

    @Override
    public ScheduleDto createSchedule(NewSchedule newSchedule) {
        Schedule schedule = newSchedule.withId(newId());
        scheduleRepository.save(schedule);
        return ScheduleDto.fromDomain(schedule);
    }

    @Override
    public List<ScheduleDto> listSchedules() {
        return scheduleRepository.findAll().stream().map(ScheduleDto::fromDomain).toList();
    }

    @Override
    public synchronized AssignmentDto assign(AssignmentRequest request) {
        ScheduleAssignment assignment = new ScheduleAssignment(
                newId(), request.scheduleId(), request.assignee(), request.period());
        requireExistingSchedule(assignment.scheduleId());
        requireExistingPerson(assignment.assignee());
        requireNoConflict(assignment);
        assignmentRepository.save(assignment);
        return AssignmentDto.fromDomain(assignment);
    }

    @Override
    public synchronized AssignmentCancellationDto cancel(String assignmentId, String reason, String author) {
        AssignmentCancellation cancellation = new AssignmentCancellation(
                findAssignmentOrThrow(assignmentId), reason, author, LocalDateTime.now(clock));
        assignmentRepository.save(cancellation);
        return AssignmentCancellationDto.fromDomain(cancellation);
    }

    @Override
    public List<AssignmentDto> listAssignments() {
        return assignmentRepository.findInForce().stream().map(AssignmentDto::fromDomain).toList();
    }

    @Override
    public List<AssignmentCancellationDto> listCancellations() {
        return assignmentRepository.findCancellations().stream().map(AssignmentCancellationDto::fromDomain).toList();
    }

    private void requireExistingSchedule(String scheduleId) {
        if (scheduleRepository.findById(scheduleId).isEmpty()) {
            throw new ScheduleNotFoundException(scheduleId);
        }
    }

    private void requireExistingPerson(Assignee assignee) {
        if (assignee instanceof Assignee.Individual individual
                && personRepository.findById(individual.personId()).isEmpty()) {
            throw new PersonNotFoundException(individual.personId());
        }
    }

    private void requireNoConflict(ScheduleAssignment assignment) {
        if (assignmentRepository.findInForce().stream().anyMatch(assignment::conflictsWith)) {
            throw new DomainException("There is already an assignment starting on "
                    + assignment.period().start() + "; cancel it first");
        }
    }

    private ScheduleAssignment findAssignmentOrThrow(String assignmentId) {
        return assignmentRepository.findInForce().stream()
                .filter(assignment -> assignment.id().equals(assignmentId))
                .findFirst()
                .orElseThrow(() -> new AssignmentNotFoundException(assignmentId));
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }
}
