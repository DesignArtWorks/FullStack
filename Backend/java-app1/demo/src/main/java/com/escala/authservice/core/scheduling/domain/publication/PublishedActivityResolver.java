package com.escala.authservice.core.scheduling.domain.publication;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Escolhe a versao que vale em cada dia. Republicar no meio do mes nao muda os dias passados, e um ciclo
 * arquivado deixa de valer quando outro, publicado depois, alcanca a mesma pessoa no mesmo mes.
 */
public class PublishedActivityResolver {

    /** @param versions versoes do mesmo mes, sem as desfeitas */
    public List<PublishedActivity> resolve(Collection<PublishedVersion> versions, LocalDate from, LocalDate to) {
        List<PublishedActivity> result = new ArrayList<>();
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            Collection<PublishedVersion> valid = validOn(versions, day);
            for (PublishedVersion version : valid) {
                PublishedActivity activity = version.activities().get(day);
                if (activity != null && !(version.archived() && replaced(version, valid))) {
                    result.add(activity);
                }
            }
        }
        return result;
    }

    private static Collection<PublishedVersion> validOn(Collection<PublishedVersion> versions, LocalDate day) {
        Map<UUID, PublishedVersion> latest = new HashMap<>();
        versions.stream()
                .filter(version -> !version.effectiveFrom().isAfter(day))
                .sorted(Comparator.comparingInt(PublishedVersion::businessVersion))
                .forEach(version -> latest.put(version.cycleId(), version));
        return latest.values();
    }

    private static boolean replaced(PublishedVersion archived, Collection<PublishedVersion> valid) {
        return valid.stream().anyMatch(other -> other.reachesPerson()
                && !other.cycleId().equals(archived.cycleId())
                && other.publishedAt().isAfter(archived.publishedAt()));
    }
}
