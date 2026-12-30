package es.ulpgc.is2.presencia.frontend.clockin.infrastructure;

import es.ulpgc.is2.presencia.frontend.clockin.application.model.ClientClockEvent;
import es.ulpgc.is2.presencia.frontend.clockin.application.model.ClientPerson;
import es.ulpgc.is2.presencia.frontend.clockin.application.port.out.ClockInGateway;
import es.ulpgc.is2.presencia.frontend.clockin.infrastructure.ui.ClockInPanel;
import es.ulpgc.is2.presencia.frontend.shared.application.BackendException;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Uses the panel without a window or a backend: the gateway is replaced by a fake. */
class ClockInPanelTest {
    private final FakeClockInGateway gateway = new FakeClockInGateway();
    private final ClockInPanel panel = new ClockInPanel(gateway);

    @Test
    void confirmsTheEventWithTheTimeOfTheBackend() throws Exception {
        load();

        press("Fichar entrada");
        waitFor("Persona Uno: entrada registrada a las 08:00:05 del 09/01/2026");
        press("Fichar salida");
        waitFor("Persona Uno: salida registrada a las 08:00:05 del 09/01/2026");

        assertEquals(List.of("in P001", "out P001"), gateway.requests);
    }

    @Test
    void showsWhyAnEventIsRejectedAndAllowsTryingAgain() throws Exception {
        load();
        gateway.rejection = "Person P001 has already clocked in";

        press("Fichar entrada");

        waitFor("Person P001 has already clocked in");
        assertTrue(button("Fichar salida").isEnabled());
    }

    @Test
    void doesNotAllowClockingTwiceWhileWaiting() throws Exception {
        load();
        gateway.answer = new CountDownLatch(1);

        press("Fichar entrada");
        press("Fichar entrada");
        assertFalse(button("Fichar entrada").isEnabled());
        gateway.answer.countDown();

        waitFor("Persona Uno: entrada registrada a las 08:00:05 del 09/01/2026");
        assertEquals(List.of("in P001"), gateway.requests);
    }

    @Test
    void canLoadThePeopleAgainAfterAFailure() throws Exception {
        gateway.rejection = "Cannot reach the backend";
        SwingUtilities.invokeAndWait(panel::loadPeople);
        waitFor("Cannot reach the backend");
        assertFalse(button("Fichar entrada").isEnabled());

        gateway.rejection = null;
        press("Actualizar");

        waitUntil(() -> button("Fichar entrada").isEnabled());
    }

    private void load() throws Exception {
        SwingUtilities.invokeAndWait(panel::loadPeople);
        waitUntil(() -> button("Fichar entrada").isEnabled());
    }

    private void press(String text) throws Exception {
        SwingUtilities.invokeAndWait(() -> button(text).doClick(0));
    }

    private void waitFor(String message) throws Exception {
        waitUntil(() -> descendantsOf(panel).anyMatch(each -> each instanceof JLabel label && message.equals(label.getText())));
    }

    private static void waitUntil(BooleanSupplier condition) throws Exception {
        boolean[] met = new boolean[1];
        for (int i = 0; i < 200 && !met[0]; i++) {
            SwingUtilities.invokeAndWait(() -> met[0] = condition.getAsBoolean());
            Thread.sleep(10);
        }
        assertTrue(met[0], "The panel did not reach the expected state");
    }

    private JButton button(String text) {
        return descendantsOf(panel)
                .filter(each -> each instanceof JButton button && text.equals(button.getText()))
                .map(JButton.class::cast)
                .findFirst().orElseThrow();
    }

    private static Stream<Component> descendantsOf(Container container) {
        return Stream.of(container.getComponents()).flatMap(child ->
                Stream.concat(Stream.of(child), child instanceof Container inner ? descendantsOf(inner) : Stream.empty()));
    }

    private static class FakeClockInGateway implements ClockInGateway {
        final List<String> requests = new ArrayList<>();
        volatile String rejection;
        volatile CountDownLatch answer = new CountDownLatch(0);

        @Override
        public List<ClientPerson> listPeople() {
            rejectIfAsked();
            return List.of(new ClientPerson("P001", "Persona Uno", "Equipo A"));
        }

        @Override
        public ClientClockEvent clockIn(String personId) {
            return clock("in " + personId, "IN");
        }

        @Override
        public ClientClockEvent clockOut(String personId) {
            return clock("out " + personId, "OUT");
        }

        private ClientClockEvent clock(String request, String type) {
            requests.add(request);
            rejectIfAsked();
            try {
                answer.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return new ClientClockEvent(type, LocalDateTime.of(2026, 1, 9, 8, 0, 5));
        }

        private void rejectIfAsked() {
            if (rejection != null) {
                throw new BackendException(rejection);
            }
        }
    }
}
