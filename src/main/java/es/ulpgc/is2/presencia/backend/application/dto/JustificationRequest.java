package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.IncidentType;

import java.time.LocalDateTime;

/** The incident is identified by its type and the start of its slot. */
public record JustificationRequest(String personId, IncidentType type, LocalDateTime slotStart, String reason, String author) {}
