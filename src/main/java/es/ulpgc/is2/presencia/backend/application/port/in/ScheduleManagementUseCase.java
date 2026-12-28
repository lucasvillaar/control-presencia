package es.ulpgc.is2.presencia.backend.application.port.in;

import es.ulpgc.is2.presencia.backend.application.dto.NewSchedule;
import es.ulpgc.is2.presencia.backend.application.dto.ScheduleDto;

import java.util.List;

public interface ScheduleManagementUseCase {
    ScheduleDto createSchedule(NewSchedule newSchedule);
    List<ScheduleDto> listSchedules();
}
