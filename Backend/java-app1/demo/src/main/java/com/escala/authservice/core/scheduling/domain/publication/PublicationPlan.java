package com.escala.authservice.core.scheduling.domain.publication;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** O que a publicacao cria, cancela e desfaz. {@code conflicts} impede a gravacao. */
public record PublicationPlan(
        List<PlannedDay> shiftsToCreate,
        Set<UUID> shiftsToCancel,
        Set<UUID> shiftsToRestore,
        Set<UUID> swapsToCancel,
        Set<UUID> swapsKept,
        List<PlannedDay> conflicts
) {
}
