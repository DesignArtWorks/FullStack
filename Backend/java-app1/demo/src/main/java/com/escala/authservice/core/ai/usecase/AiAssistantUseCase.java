package com.escala.authservice.core.ai.usecase;

import com.escala.authservice.core.ai.port.AiProviderPort;
import com.escala.authservice.entity.AiUsage;
import com.escala.authservice.entity.Company;
import com.escala.authservice.entity.User;
import com.escala.authservice.repository.AiUsageRepository;
import com.escala.authservice.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AiAssistantUseCase {
    private final AiProviderPort aiProviderPort;
    private final AiUsageRepository aiUsageRepository;
    private final CurrentUserService currentUserService;
    private final AiCreditGuard aiCreditGuard;

    @Transactional
    public String executeAiTask(String userEmail, String feature, Map<String, Object> context, String instruction) {
        User user = currentUserService.requireCurrentUser(userEmail);
        Company company = user.getCompany();
        aiCreditGuard.requireAvailableCredit(company);

        String response = aiProviderPort.generateResponse(context, instruction);

        AiUsage usage = AiUsage.builder()
                .user(user)
                .company(company)
                .feature(feature)
                .usedAt(OffsetDateTime.now())
                .creditsConsumed(1)
                .promptRef(instruction.length() > 255 ? instruction.substring(0, 252) + "..." : instruction)
                .build();
        aiUsageRepository.save(usage);

        return response;
    }
}
