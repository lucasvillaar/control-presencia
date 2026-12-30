package es.ulpgc.is2.presencia.frontend.clockin.application.model;

import java.time.LocalDateTime;

/** An event already recorded, with the time decided by the backend. */
public record ClientClockEvent(String type, LocalDateTime timestamp) {}
