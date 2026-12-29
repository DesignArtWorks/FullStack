package com.escala.authservice.core.ai.usecase;

import com.escala.authservice.core.commercial.domain.PlanLimit;
import com.escala.authservice.core.commercial.usecase.CheckPlanLimitUseCase;
import com.escala.authservice.entity.Company;
import com.escala.authservice.repository.AiUsageRepository;
import com.escala.authservice.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;

/** Regra unica de acesso a IA: todo fluxo que registra uso de IA passa por aqui antes. */
@Service
@RequiredArgsConstructor
public class AiCreditGuard {
    private final AiUsageRepository aiUsageRepository;
    private final CompanyRepository companyRepository;
    private final CheckPlanLimitUseCase checkPlanLimitUseCase;

    /**
     * Exige trial vigente, plano com IA e credito disponivel no mes. Trava a empresa ate o fim da transacao
     * de quem chama, para que ler o consumo e registrar o novo uso sejam atomicos.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void requireAvailableCredit(Company company) {
        companyRepository.lockById(company.getId());

        checkPlanLimitUseCase.validateTrialNotExpired(company.getPlanType(), company.getTrialExpiresAt(), OffsetDateTime.now());
        checkPlanLimitUseCase.validateFeatureAccess(company.getPlanType(), "AI_ASSISTANT");

        PlanLimit limits = PlanLimit.getLimitsForPlan(company.getPlanType());
        OffsetDateTime startOfMonth = OffsetDateTime.now().withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS);
        long usedThisMonth = aiUsageRepository.countByCompanyAndUsedAtGreaterThanEqual(company, startOfMonth);
        if (usedThisMonth >= limits.getAiCreditsPerMonth()) {
            throw new IllegalStateException("Limite de créditos de IA para o mês atingido (" + limits.getAiCreditsPerMonth() + "). Faça upgrade ou aguarde o próximo ciclo.");
        }
    }
}
