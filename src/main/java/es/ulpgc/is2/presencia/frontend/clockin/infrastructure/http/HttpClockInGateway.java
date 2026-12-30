package es.ulpgc.is2.presencia.frontend.clockin.infrastructure.http;

import com.fasterxml.jackson.core.type.TypeReference;
import es.ulpgc.is2.presencia.frontend.clockin.application.model.ClientClockEvent;
import es.ulpgc.is2.presencia.frontend.clockin.application.model.ClientPerson;
import es.ulpgc.is2.presencia.frontend.clockin.application.port.out.ClockInGateway;
import es.ulpgc.is2.presencia.frontend.shared.infrastructure.BackendClient;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class HttpClockInGateway implements ClockInGateway {
    private static final TypeReference<List<ClientPerson>> PEOPLE = new TypeReference<>() {};
    private static final TypeReference<ClientClockEvent> CLOCK_EVENT = new TypeReference<>() {};

    private final BackendClient backend;

    public HttpClockInGateway(BackendClient backend) {
        this.backend = Objects.requireNonNull(backend, "BackendClient cannot be null");
    }

    @Override
    public List<ClientPerson> listPeople() {
        return backend.get("/api/people", PEOPLE);
    }

    @Override
    public ClientClockEvent clockIn(String personId) {
        return clock(personId, "IN");
    }

    @Override
    public ClientClockEvent clockOut(String personId) {
        return clock(personId, "OUT");
    }

    private ClientClockEvent clock(String personId, String type) {
        return backend.post("/api/people/" + personId + "/clock-events", Map.of("type", type), CLOCK_EVENT);
    }
}
