package com.escala.authservice.core.scheduling.domain.publication;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Como voltar ao estado anterior a uma publicacao.
 *
 * @param shiftsToCancel      turnos criados por ela
 * @param shiftsToCancelAgain turnos que ela devolveu ao desfazer trocas
 * @param shiftsToRestore     turnos que ela cancelou
 * @param swapsToRestore      trocas que ela desfez
 * @param keptDays            dias que ela alcancou e que ja passaram ou comecaram: nao mudam
 * @param laterChanges        mudancas posteriores; se houver alguma, nada e desfeito
 * @param startedSwapDays     dias ja iniciados de trocas a devolver; se houver algum, nada e desfeito
 */
public record UndoPlan(
        Set<UUID> shiftsToCancel,
        Set<UUID> shiftsToCancelAgain,
        Set<UUID> shiftsToRestore,
        Set<UUID> swapsToRestore,
        List<PersonDay> keptDays,
        List<LaterChange> laterChanges,
        List<PersonDay> startedSwapDays
) {
}
