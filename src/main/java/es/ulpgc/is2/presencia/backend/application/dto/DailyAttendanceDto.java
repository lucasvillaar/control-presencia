package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.DailyAttendance;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.domain.ReviewedIncident;
import es.ulpgc.is2.presencia.backend.domain.Schedule;

import java.util.List;

/** Everything needed to explain the day of a person. The balance is negative when time is missing. */
public record DailyAttendanceDto(
        String personId,
        String personName,
        String date,
        ScheduleDto schedule,
        String status,
        List<IntervalDto> slots,
        List<IntervalDto> sessions,
        long expectedSeconds,
        long workedSeconds,
        long balanceSeconds,
        List<IncidentDto> incidents
) {
    public static DailyAttendanceDto fromDomain(Person person, Schedule schedule, DailyAttendance attendance,
                                                List<ReviewedIncident> incidents) {
        return new DailyAttendanceDto(
                person.id(),
                person.name(),
                attendance.date().toString(),
                ScheduleDto.fromDomain(schedule),
                attendance.status().name(),
                schedule.slotsOn(attendance.date()).stream()
                        .map(slot -> IntervalDto.fromDomain(slot, attendance.date()))
                        .toList(),
                attendance.sessions().stream().map(IntervalDto::fromDomain).toList(),
                attendance.expected().toSeconds(),
                attendance.worked().toSeconds(),
                attendance.balance().toSeconds(),
                incidents.stream().map(IncidentDto::fromDomain).toList()
        );
    }
}
