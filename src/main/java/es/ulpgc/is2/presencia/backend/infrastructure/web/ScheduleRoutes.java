package es.ulpgc.is2.presencia.backend.infrastructure.web;

import es.ulpgc.is2.presencia.backend.application.dto.AssignmentCancellationDto;
import es.ulpgc.is2.presencia.backend.application.dto.AssignmentDto;
import es.ulpgc.is2.presencia.backend.application.dto.AssignmentRequest;
import es.ulpgc.is2.presencia.backend.application.dto.NewSchedule;
import es.ulpgc.is2.presencia.backend.application.port.in.ScheduleAssignmentUseCase;
import es.ulpgc.is2.presencia.backend.application.port.in.ScheduleManagementUseCase;
import es.ulpgc.is2.presencia.backend.domain.Assignee;
import es.ulpgc.is2.presencia.backend.domain.Period;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class ScheduleRoutes {
    private final ScheduleManagementUseCase schedules;
    private final ScheduleAssignmentUseCase assignments;

    public ScheduleRoutes(ScheduleManagementUseCase schedules, ScheduleAssignmentUseCase assignments) {
        this.schedules = Objects.requireNonNull(schedules, "ScheduleManagementUseCase cannot be null");
        this.assignments = Objects.requireNonNull(assignments, "ScheduleAssignmentUseCase cannot be null");
    }

    public List<Route> routes() {
        return List.of(
                Route.of("GET", "/api/schedules", 200, request -> schedules.listSchedules()),
                Route.of("POST", "/api/schedules", 201, request ->
                        schedules.createSchedule(request.bodyAs(NewSchedule.class))),
                Route.of("GET", "/api/assignments", 200, request -> assignments.listAssignments()),
                Route.of("POST", "/api/assignments", 201, this::assign),
                Route.of("GET", "/api/assignments/cancellations", 200, request -> assignments.listCancellations()),
                Route.of("POST", "/api/assignments/{assignmentId}/cancellation", 201, this::cancel)
        );
    }

    private AssignmentDto assign(Request request) throws IOException {
        AssignmentBody body = request.bodyAs(AssignmentBody.class);
        return assignments.assign(new AssignmentRequest(
                body.scheduleId(), body.assignee(), new Period(body.start(), body.end())));
    }

    private AssignmentCancellationDto cancel(Request request) throws IOException {
        CancellationBody body = request.bodyAs(CancellationBody.class);
        return assignments.cancel(request.pathParameter(), body.reason(), body.author());
    }

    private record AssignmentBody(String scheduleId, String personId, String team, LocalDate start, LocalDate end) {

        Assignee assignee() {
            if ((personId == null) == (team == null)) {
                throw new IllegalArgumentException("Either a person or a team is required, but not both");
            }
            return personId != null ? new Assignee.Individual(personId) : new Assignee.Team(team);
        }
    }

    private record CancellationBody(String reason, String author) {}
}
