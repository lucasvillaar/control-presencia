package es.ulpgc.is2.presencia.backend.domain;

import java.time.LocalDate;
import java.util.List;

public interface Schedule {

    String id();

    String name();

    /**
     * Slots that start on the given date, in chronological order. The list is
     * empty on days off. A slot crossing midnight belongs to the day it starts.
     */
    List<TimeSlot> slotsOn(LocalDate date);

    /** Whether holidays are days off, or the service must be covered anyway. */
    boolean observesHolidays();
}
