package com.escala.authservice.core.commercial.usecase;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CheckPlanLimitUseCaseTest {

    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-28T12:00:00Z");

    private final CheckPlanLimitUseCase useCase = new CheckPlanLimitUseCase();

    @Test
    @DisplayName("trial vence exatamente no instante de expiracao")
    void trialExpiresAtTheExactInstant() {
        assertDoesNotThrow(() -> useCase.validateTrialNotExpired("TRIAL", NOW.plusNanos(1), NOW));
        assertThrows(IllegalStateException.class, () -> useCase.validateTrialNotExpired("TRIAL", NOW, NOW));
        assertThrows(IllegalStateException.class, () -> useCase.validateTrialNotExpired("trial", NOW.minusDays(1), NOW));
    }

    @Test
    @DisplayName("plano pago ignora a data do trial antigo e trial sem data segue vigente")
    void ignoresPaidPlansAndMissingDate() {
        assertDoesNotThrow(() -> useCase.validateTrialNotExpired("CRITICAL", NOW.minusDays(1), NOW));
        assertDoesNotThrow(() -> useCase.validateTrialNotExpired("TRIAL", null, NOW));
        assertDoesNotThrow(() -> useCase.validateTrialNotExpired(null, NOW.minusDays(1), NOW));
    }
}
