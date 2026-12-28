package com.escala.authservice.core.scheduling.domain.publication;

import com.escala.authservice.entity.SwapStatus;

import java.util.UUID;

/**
 * Troca pendente ou aplicada. {@code originalDayFree} informa se a pessoa esta sem turno ativo no dia
 * original, condicao para devolver esse turno quando a troca e desfeita.
 */
public record CurrentSwap(
        UUID id,
        SwapStatus status,
        CurrentShift original,
        CurrentShift compensation,
        boolean originalDayFree
) {
    public boolean applied() {
        return status == SwapStatus.APPROVED || status == SwapStatus.EFFECTIVE;
    }
}
