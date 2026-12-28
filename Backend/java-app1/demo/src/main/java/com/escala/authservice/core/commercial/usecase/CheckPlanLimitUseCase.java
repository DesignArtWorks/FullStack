package com.escala.authservice.core.commercial.usecase;

import com.escala.authservice.core.commercial.domain.PlanLimit;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

@Service
public class CheckPlanLimitUseCase {

    public boolean canAddEmployee(String planType, int currentEmployeeCount) {
        PlanLimit limit = PlanLimit.getLimitsForPlan(planType);
        return currentEmployeeCount < limit.getMaxEmployees();
    }

    /** Sem data de vencimento, o trial e tratado como vigente. */
    public void validateTrialNotExpired(String planType, OffsetDateTime trialExpiresAt, OffsetDateTime now) {
        if ("TRIAL".equalsIgnoreCase(planType) && trialExpiresAt != null && !now.isBefore(trialExpiresAt)) {
            throw new IllegalStateException("Seu período de trial terminou. Faça upgrade do seu plano para continuar usando esta funcionalidade.");
        }
    }

    public void validateFeatureAccess(String planType, String feature) {
        PlanLimit limit = PlanLimit.getLimitsForPlan(planType);
        boolean hasAccess = switch (feature.toUpperCase()) {
            case "GEOLOCATION" -> limit.isAllowsGeolocation();
            case "AI_ASSISTANT" -> limit.isAllowsAiAssistant();
            case "WORK_POSTS" -> limit.isAllowsWorkPosts();
            default -> false;
        };

        if (!hasAccess) {
            throw new IllegalStateException("O plano " + planType + " não permite o uso da funcionalidade: " + feature + ". Faça upgrade do seu plano.");
        }
    }
}
