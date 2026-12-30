package es.ulpgc.is2.presencia.backend.infrastructure.web;

import es.ulpgc.is2.presencia.backend.application.port.in.AttendanceQueryUseCase;
import es.ulpgc.is2.presencia.backend.application.port.in.PersonQueryUseCase;

import java.util.List;
import java.util.Objects;

/** Routes that only read, used to look up people and their attendance. */
public class QueryRoutes {
    private final PersonQueryUseCase people;
    private final AttendanceQueryUseCase attendance;

    public QueryRoutes(PersonQueryUseCase people, AttendanceQueryUseCase attendance) {
        this.people = Objects.requireNonNull(people, "PersonQueryUseCase cannot be null");
        this.attendance = Objects.requireNonNull(attendance, "AttendanceQueryUseCase cannot be null");
    }

    public List<Route> routes() {
        return List.of(
                Route.of("GET", "/api/people", 200, request -> people.listPeople()),
                Route.of("GET", "/api/people/{personId}/attendance", 200, request ->
                        attendance.attendanceOn(request.pathParameter(), request.queryDate("date")))
        );
    }
}
