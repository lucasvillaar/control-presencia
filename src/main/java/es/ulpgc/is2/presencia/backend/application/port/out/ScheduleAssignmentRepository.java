package es.ulpgc.is2.presencia.backend.application.port.out;

import es.ulpgc.is2.presencia.backend.domain.ScheduleAssignment;

import java.util.List;

public interface ScheduleAssignmentRepository {
    /** Adds a new assignment, without replacing the previous ones. */
    void save(ScheduleAssignment assignment);
    List<ScheduleAssignment> findAll();
}
