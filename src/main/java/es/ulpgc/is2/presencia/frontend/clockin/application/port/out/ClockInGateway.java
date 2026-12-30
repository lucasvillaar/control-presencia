package es.ulpgc.is2.presencia.frontend.clockin.application.port.out;

import es.ulpgc.is2.presencia.frontend.clockin.application.model.ClientClockEvent;
import es.ulpgc.is2.presencia.frontend.clockin.application.model.ClientPerson;
import es.ulpgc.is2.presencia.frontend.shared.application.BackendException;

import java.util.List;

/** Every operation throws {@link BackendException} when it cannot be completed. */
public interface ClockInGateway {
    List<ClientPerson> listPeople();
    ClientClockEvent clockIn(String personId);
    ClientClockEvent clockOut(String personId);
}
