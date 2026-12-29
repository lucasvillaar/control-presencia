package es.ulpgc.is2.presencia.backend.infrastructure.web;

import es.ulpgc.is2.presencia.backend.application.dto.ClockEventDto;
import es.ulpgc.is2.presencia.backend.application.port.in.ClockingUseCase;
import es.ulpgc.is2.presencia.backend.domain.ClockType;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

public class ClockingRoutes {
    private final ClockingUseCase clocking;

    public ClockingRoutes(ClockingUseCase clocking) {
        this.clocking = Objects.requireNonNull(clocking, "ClockingUseCase cannot be null");
    }

    public List<Route> routes() {
        return List.of(Route.of("POST", "/api/people/{personId}/clock-events", 201, this::clock));
    }

    private ClockEventDto clock(Request request) throws IOException {
        ClockType type = request.bodyAs(ClockRequest.class).type();
        if (type == null) {
            throw new IllegalArgumentException("Clock event type is required");
        }
        return switch (type) {
            case IN -> clocking.clockIn(request.pathParameter());
            case OUT -> clocking.clockOut(request.pathParameter());
        };
    }

    private record ClockRequest(ClockType type) {}
}
