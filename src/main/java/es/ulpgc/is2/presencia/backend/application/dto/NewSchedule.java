package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.ContinuousSchedule;
import es.ulpgc.is2.presencia.backend.domain.Guard;
import es.ulpgc.is2.presencia.backend.domain.GuardSchedule;
import es.ulpgc.is2.presencia.backend.domain.RotatingShiftSchedule;
import es.ulpgc.is2.presencia.backend.domain.Schedule;
import es.ulpgc.is2.presencia.backend.domain.Shift;
import es.ulpgc.is2.presencia.backend.domain.SplitSchedule;
import es.ulpgc.is2.presencia.backend.domain.TimeSlot;
import es.ulpgc.is2.presencia.backend.domain.WorkingDays;

import java.time.LocalDate;
import java.util.List;

/**
 * Data to create a schedule. Each type knows which one it creates (Factory
 * Method), so the service does not need to tell them apart.
 */
public interface NewSchedule {

    Schedule withId(String id);

    record Continuous(String name, WorkingDays workingDays, TimeSlot slot) implements NewSchedule {
        @Override
        public Schedule withId(String id) {
            return new ContinuousSchedule(id, name, workingDays, slot);
        }
    }

    record Split(String name, WorkingDays workingDays, List<TimeSlot> slots) implements NewSchedule {
        @Override
        public Schedule withId(String id) {
            return new SplitSchedule(id, name, workingDays, slots);
        }
    }

    record Rotating(String name, LocalDate referenceDate, List<Shift> cycle) implements NewSchedule {
        @Override
        public Schedule withId(String id) {
            return new RotatingShiftSchedule(id, name, referenceDate, cycle);
        }
    }

    record OnCall(String name, List<Guard> guards) implements NewSchedule {
        @Override
        public Schedule withId(String id) {
            return new GuardSchedule(id, name, guards);
        }
    }
}
