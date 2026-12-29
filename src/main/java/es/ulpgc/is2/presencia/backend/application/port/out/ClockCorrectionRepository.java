package es.ulpgc.is2.presencia.backend.application.port.out;

import es.ulpgc.is2.presencia.backend.domain.ClockCorrection;

import java.util.List;

public interface ClockCorrectionRepository {
    /** Saves the correction and its added events, or nothing at all. */
    void save(ClockCorrection correction);

    /** Returns every correction of the person, the oldest first. */
    List<ClockCorrection> findByPerson(String personId);
}
