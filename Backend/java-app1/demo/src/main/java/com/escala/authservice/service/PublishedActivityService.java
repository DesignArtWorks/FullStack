package com.escala.authservice.service;

import com.escala.authservice.core.scheduling.domain.publication.PublishedActivity;
import com.escala.authservice.core.scheduling.domain.publication.PublishedActivityResolver;
import com.escala.authservice.core.scheduling.domain.publication.PublishedVersion;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.entity.ScheduleCycle;
import com.escala.authservice.entity.ScheduleCyclePublication;
import com.escala.authservice.entity.ScheduleCyclePublicationItem;
import com.escala.authservice.entity.ScheduleCycleStatus;
import com.escala.authservice.repository.ScheduleCyclePublicationItemRepository;
import com.escala.authservice.repository.ScheduleCyclePublicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Treinamentos e cursos publicados, vistos so pelo proprio colaborador (184-ciclo-escala-diaria, FR-008).
 * Le a copia publicada: uma retificacao em edicao nao aparece.
 */
@Service
@RequiredArgsConstructor
public class PublishedActivityService {
    private static final int MAX_DAYS = 366;

    private final CurrentUserService currentUserService;
    private final CurrentEmployeeResolver currentEmployeeResolver;
    private final ScheduleCyclePublicationRepository publicationRepository;
    private final ScheduleCyclePublicationItemRepository itemRepository;
    private final PublishedActivityResolver resolver;

    @Transactional(readOnly = true)
    public List<PublishedActivity> listOwn(String email, LocalDate inicio, LocalDate fim) {
        Employee employee = currentEmployeeResolver.resolve(currentUserService.requireCurrentUser(email));
        LocalDate from = inicio == null ? YearMonth.now().atDay(1) : inicio;
        LocalDate to = fim == null ? YearMonth.from(from).atEndOfMonth() : fim;
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw new IllegalArgumentException("Informe um periodo de ate um ano, com inicio antes do fim");
        }

        UUID companyId = employee.getCompany().getId();
        List<ScheduleCyclePublication> publications = publicationRepository.findPublishedInMonths(
                companyId, monthIndex(YearMonth.from(from)), monthIndex(YearMonth.from(to)));
        if (publications.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<ScheduleCyclePublicationItem>> items = itemRepository.findOfEmployee(
                        companyId, employee.getId(), publications.stream().map(ScheduleCyclePublication::getId).toList())
                .stream().collect(Collectors.groupingBy(item -> item.getPublication().getId()));
        Map<YearMonth, List<PublishedVersion>> versions = publications.stream().collect(Collectors.groupingBy(
                publication -> YearMonth.of(publication.getCycle().getYear(), publication.getCycle().getMonth()),
                Collectors.mapping(
                        publication -> toVersion(publication, items.getOrDefault(publication.getId(), List.of())),
                        Collectors.toList())));

        List<PublishedActivity> activities = new ArrayList<>();
        for (YearMonth month = YearMonth.from(from); !month.isAfter(YearMonth.from(to)); month = month.plusMonths(1)) {
            LocalDate first = month.atDay(1).isBefore(from) ? from : month.atDay(1);
            LocalDate last = month.atEndOfMonth().isAfter(to) ? to : month.atEndOfMonth();
            activities.addAll(resolver.resolve(versions.getOrDefault(month, List.of()), first, last));
        }
        return activities;
    }

    private static int monthIndex(YearMonth month) {
        return month.getYear() * 12 + month.getMonthValue();
    }

    private static PublishedVersion toVersion(
            ScheduleCyclePublication publication, List<ScheduleCyclePublicationItem> items) {
        ScheduleCycle cycle = publication.getCycle();
        // So treinamento e curso: folga nao precisa de aviso e o motivo de uma ausencia nao e exposto aqui.
        Map<LocalDate, PublishedActivity> activities = items.stream()
                .filter(item -> "NEUTRAL".equals(item.getLegendImpact()))
                .collect(Collectors.toMap(
                        ScheduleCyclePublicationItem::getAssignmentDate,
                        item -> new PublishedActivity(item.getAssignmentDate(), item.getLegendCode(),
                                item.getLegendLabel(), item.getModality().name())));
        return new PublishedVersion(
                cycle.getId(),
                cycle.getStatus() == ScheduleCycleStatus.ARQUIVADO,
                publication.getBusinessVersion(),
                publication.getEffectiveFrom(),
                publication.getPublishedAt(),
                !items.isEmpty(),
                activities);
    }
}
