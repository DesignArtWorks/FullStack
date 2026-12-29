package com.escala.authservice.core.scheduling.domain.publication;

import java.time.LocalDate;
import java.util.UUID;

/** Mudanca feita na escala de uma pessoa depois da publicacao. */
public record LaterChange(UUID employeeId, LocalDate date, Kind kind) {
    public enum Kind {
        SHIFT("turno alterado"),
        SWAP("troca aberta ou decidida"),
        ABSENCE("falta registrada"),
        ATTENDANCE("ponto registrado");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public PersonDay day() {
        return new PersonDay(employeeId, date);
    }
}
