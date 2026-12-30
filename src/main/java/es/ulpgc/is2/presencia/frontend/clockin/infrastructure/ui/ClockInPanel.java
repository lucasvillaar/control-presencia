package es.ulpgc.is2.presencia.frontend.clockin.infrastructure.ui;

import es.ulpgc.is2.presencia.frontend.clockin.application.model.ClientClockEvent;
import es.ulpgc.is2.presencia.frontend.clockin.application.model.ClientPerson;
import es.ulpgc.is2.presencia.frontend.clockin.application.port.out.ClockInGateway;
import es.ulpgc.is2.presencia.frontend.shared.infrastructure.AsyncTask;

import javax.swing.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Lets a person clock in or out and shows what the backend answered. */
public class ClockInPanel extends JPanel {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss 'del' dd/MM/yyyy");
    private static final Color SUCCESS = new Color(20, 110, 50);
    private static final Color FAILURE = new Color(180, 30, 30);

    private final ClockInGateway gateway;
    private final JComboBox<ClientPerson> personBox = new JComboBox<>();
    private final JButton entryButton = new JButton("Fichar entrada");
    private final JButton exitButton = new JButton("Fichar salida");
    private final JButton reloadButton = new JButton("Actualizar");
    private final JLabel resultLabel = new JLabel(" ", SwingConstants.CENTER);

    public ClockInPanel(ClockInGateway gateway) {
        super(new BorderLayout(12, 20));
        this.gateway = Objects.requireNonNull(gateway, "ClockInGateway cannot be null");
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        JLabel title = new JLabel("Control de presencia: fichaje", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        personBox.setRenderer(new PersonRenderer());
        entryButton.addActionListener(e -> clock("entrada", gateway::clockIn));
        exitButton.addActionListener(e -> clock("salida", gateway::clockOut));
        reloadButton.addActionListener(e -> loadPeople());

        add(title, BorderLayout.NORTH);
        add(buildForm(), BorderLayout.CENTER);
        add(resultLabel, BorderLayout.SOUTH);
        setBusy(false);
    }

    public void loadPeople() {
        setBusy(true);
        show("Cargando personas...", Color.DARK_GRAY);
        AsyncTask.run(gateway::listPeople, this::showPeople, this::showFailure);
    }

    private JPanel buildForm() {
        JPanel person = new JPanel(new BorderLayout(10, 0));
        person.add(new JLabel("Persona:"), BorderLayout.WEST);
        person.add(personBox, BorderLayout.CENTER);
        person.add(reloadButton, BorderLayout.EAST);

        JPanel buttons = new JPanel(new GridLayout(1, 2, 12, 0));
        buttons.add(entryButton);
        buttons.add(exitButton);

        JPanel form = new JPanel(new BorderLayout(0, 16));
        form.add(person, BorderLayout.NORTH);
        form.add(buttons, BorderLayout.CENTER);
        return form;
    }

    private void clock(String action, Function<String, ClientClockEvent> request) {
        ClientPerson person = (ClientPerson) personBox.getSelectedItem();
        setBusy(true);
        show("Registrando " + action + "...", Color.DARK_GRAY);
        AsyncTask.run(() -> request.apply(person.id()), event -> {
            setBusy(false);
            show(person.name() + ": " + action + " registrada a las " + TIME.format(event.timestamp()), SUCCESS);
        }, this::showFailure);
    }

    private void showPeople(List<ClientPerson> people) {
        personBox.setModel(new DefaultComboBoxModel<>(people.toArray(ClientPerson[]::new)));
        setBusy(false);
        show(people.isEmpty() ? "No hay personas registradas" : " ", Color.DARK_GRAY);
    }

    private void showFailure(String reason) {
        setBusy(false);
        show(reason, FAILURE);
    }

    /** Nothing can be pressed while a request is in progress, so it is never sent twice. */
    private void setBusy(boolean busy) {
        boolean canClock = !busy && personBox.getSelectedItem() != null;
        personBox.setEnabled(canClock);
        entryButton.setEnabled(canClock);
        exitButton.setEnabled(canClock);
        reloadButton.setEnabled(!busy);
    }

    private void show(String message, Color color) {
        resultLabel.setText(message);
        resultLabel.setForeground(color);
    }

    private static class PersonRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            String text = value instanceof ClientPerson person
                    ? person.name() + " (" + person.team() + ")"
                    : "";
            return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
        }
    }
}
