package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleAssignmentRepository;
import es.ulpgc.is2.presencia.backend.domain.AssignmentCancellation;
import es.ulpgc.is2.presencia.backend.domain.ScheduleAssignment;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

class FakeScheduleAssignmentRepository implements ScheduleAssignmentRepository {
    private final List<ScheduleAssignment> inForce = new CopyOnWriteArrayList<>();
    private final List<AssignmentCancellation> cancellations = new CopyOnWriteArrayList<>();

    @Override
    public void save(ScheduleAssignment assignment) {
        inForce.add(assignment);
    }

    @Override
    public void save(AssignmentCancellation cancellation) {
        inForce.remove(cancellation.assignment());
        cancellations.add(cancellation);
    }

    @Override
    public List<ScheduleAssignment> findInForce() {
        return List.copyOf(inForce);
    }

    @Override
    public List<AssignmentCancellation> findCancellations() {
        return List.copyOf(cancellations);
    }
}
