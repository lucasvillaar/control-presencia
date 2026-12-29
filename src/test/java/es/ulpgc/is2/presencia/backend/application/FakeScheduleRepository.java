package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleRepository;
import es.ulpgc.is2.presencia.backend.domain.Schedule;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class FakeScheduleRepository implements ScheduleRepository {
    private final List<Schedule> schedules = new ArrayList<>();

    @Override
    public void save(Schedule schedule) {
        schedules.add(schedule);
    }

    @Override
    public Optional<Schedule> findById(String scheduleId) {
        return schedules.stream().filter(schedule -> schedule.id().equals(scheduleId)).findFirst();
    }

    @Override
    public List<Schedule> findAll() {
        return List.copyOf(schedules);
    }
}
