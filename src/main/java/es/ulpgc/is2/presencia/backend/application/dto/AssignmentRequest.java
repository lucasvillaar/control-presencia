package es.ulpgc.is2.presencia.backend.application.dto;

import es.ulpgc.is2.presencia.backend.domain.Assignee;
import es.ulpgc.is2.presencia.backend.domain.Period;

public record AssignmentRequest(String scheduleId, Assignee assignee, Period period) {}
