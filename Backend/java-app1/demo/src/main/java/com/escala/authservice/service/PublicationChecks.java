package com.escala.authservice.service;

import com.escala.authservice.core.scheduling.domain.publication.CurrentShift;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.scheduling.domain.policy.JornadaPlanejada;
import com.escala.authservice.scheduling.domain.policy.LaborRuleEngine;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Recusas comuns a publicar e a desfazer a publicacao de um ciclo. */
final class PublicationChecks {
    static final int LABOR_RULE_WINDOW_DAYS = 7;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int MAX_LISTED_PROBLEMS = 5;
    private static final LaborRuleEngine LABOR_RULES = new LaborRuleEngine();

    private PublicationChecks() {
    }

    /** Valida os turnos alterados contra a escala que resulta da operacao (FR-010). */
    static void requireLaborRules(
            Collection<JornadaPlanejada> unchanged, List<JornadaPlanejada> changed, Map<UUID, Employee> employees) {
        Map<UUID, List<JornadaPlanejada>> resulting = new HashMap<>();
        unchanged.forEach(jornada -> add(resulting, jornada));
        changed.forEach(jornada -> add(resulting, jornada));

        List<String> problems = new ArrayList<>();
        for (JornadaPlanejada jornada : changed) {
            List<JornadaPlanejada> related = resulting.get(jornada.funcionarioId()).stream()
                    .filter(other -> other != jornada)
                    .toList();
            var result = LABOR_RULES.validar(jornada, related);
            if (!result.aprovado()) {
                problems.add(describe(employees.get(jornada.funcionarioId()), jornada.data())
                        + ": " + String.join(", ", result.violacoes()));
            }
        }
        refuse("Regra de jornada violada", problems);
    }

    private static void add(Map<UUID, List<JornadaPlanejada>> resulting, JornadaPlanejada jornada) {
        resulting.computeIfAbsent(jornada.funcionarioId(), ignored -> new ArrayList<>()).add(jornada);
    }

    static JornadaPlanejada toJornada(CurrentShift shift) {
        return new JornadaPlanejada(
                shift.employeeId(), shift.date(), shift.startTime(), shift.endTime(), shift.pattern());
    }

    static String describe(Employee employee, LocalDate date) {
        return employee.getFullName() + " em " + DAY.format(date);
    }

    static String format(LocalDate date) {
        return DAY.format(date);
    }

    static void refuse(String message, List<String> problems) {
        if (problems.isEmpty()) {
            return;
        }
        String listed = problems.stream().limit(MAX_LISTED_PROBLEMS).collect(Collectors.joining("; "));
        int remaining = problems.size() - MAX_LISTED_PROBLEMS;
        throw new IllegalStateException(message + ": " + listed + (remaining > 0 ? "; e mais " + remaining : "") + ".");
    }
}
