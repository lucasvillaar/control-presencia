package es.ulpgc.is2.presencia.backend.infrastructure.web;

import es.ulpgc.is2.presencia.backend.application.dto.ClockCorrectionDto;
import es.ulpgc.is2.presencia.backend.application.dto.CorrectionRequest;
import es.ulpgc.is2.presencia.backend.application.dto.IncidentDto;
import es.ulpgc.is2.presencia.backend.application.dto.JustificationRequest;
import es.ulpgc.is2.presencia.backend.application.port.in.ClockCorrectionUseCase;
import es.ulpgc.is2.presencia.backend.application.port.in.IncidentJustificationUseCase;
import es.ulpgc.is2.presencia.backend.domain.IncidentType;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** Routes to review what a person clocked: fix wrong events and justify incidents. */
public class ReviewRoutes {
    private final ClockCorrectionUseCase corrections;
    private final IncidentJustificationUseCase justifications;

    public ReviewRoutes(ClockCorrectionUseCase corrections, IncidentJustificationUseCase justifications) {
        this.corrections = Objects.requireNonNull(corrections, "ClockCorrectionUseCase cannot be null");
        this.justifications = Objects.requireNonNull(justifications, "IncidentJustificationUseCase cannot be null");
    }

    public List<Route> routes() {
        return List.of(
                Route.of("GET", "/api/people/{personId}/clock-events", 200, request ->
                        corrections.eventsOf(request.pathParameter())),
                Route.of("GET", "/api/people/{personId}/corrections", 200, request ->
                        corrections.correctionsOf(request.pathParameter())),
                Route.of("POST", "/api/people/{personId}/corrections", 201, this::correct),
                Route.of("POST", "/api/people/{personId}/justifications", 201, this::justify)
        );
    }

    private ClockCorrectionDto correct(Request request) throws IOException {
        CorrectionBody body = request.bodyAs(CorrectionBody.class);
        return corrections.correct(new CorrectionRequest(
                request.pathParameter(), body.voidedEventIds(), body.addedEvents(), body.reason(), body.author()));
    }

    private IncidentDto justify(Request request) throws IOException {
        JustificationBody body = request.bodyAs(JustificationBody.class);
        return justifications.justify(new JustificationRequest(
                request.pathParameter(), body.type(), body.slotStart(), body.reason(), body.author()));
    }

    private record CorrectionBody(List<String> voidedEventIds, List<CorrectionRequest.NewEvent> addedEvents,
                                  String reason, String author) {}

    private record JustificationBody(IncidentType type, LocalDateTime slotStart, String reason, String author) {}
}
