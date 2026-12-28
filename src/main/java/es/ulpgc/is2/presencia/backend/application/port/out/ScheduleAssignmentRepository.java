package es.ulpgc.is2.presencia.backend.application.port.out;

import es.ulpgc.is2.presencia.backend.domain.AssignmentCancellation;
import es.ulpgc.is2.presencia.backend.domain.ScheduleAssignment;

import java.util.List;

public interface ScheduleAssignmentRepository {
    /** Adds a new assignment, without replacing the previous ones. */
    void save(ScheduleAssignment assignment);

    /** Records that the assignment is no longer in force, without deleting it. */
    void save(AssignmentCancellation cancellation);

    /** Returns the assignments that have not been cancelled. */
    List<ScheduleAssignment> findInForce();

    /** Returns every cancellation, the oldest first. */
    List<AssignmentCancellation> findCancellations();
}
