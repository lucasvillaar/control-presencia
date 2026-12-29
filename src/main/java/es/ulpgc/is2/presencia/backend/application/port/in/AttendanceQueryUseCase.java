package es.ulpgc.is2.presencia.backend.application.port.in;

import es.ulpgc.is2.presencia.backend.application.dto.DailyAttendanceDto;

import java.time.LocalDate;

public interface AttendanceQueryUseCase {
    DailyAttendanceDto attendanceOn(String personId, LocalDate date);
}
