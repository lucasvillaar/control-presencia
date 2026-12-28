package es.ulpgc.is2.presencia.backend.domain;

/** How a clock event was recorded, so that corrections can be told apart. */
public enum ClockOrigin {
    CLOCK_APP,
    MANUAL_CORRECTION
}
