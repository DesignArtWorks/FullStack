package com.escala.authservice.core.scheduling.domain.publication;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HexFormat;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Impressao digital do que a publicacao faria. Muda quando muda o ciclo, a escala diaria, uma troca
 * ou o dia, e por isso identifica uma previa que ficou velha.
 */
public final class PublicationReference {
    private PublicationReference() {
    }

    /**
     * @param cycleDays     dias do ciclo, inclusive folgas e treinamentos
     * @param cancelled     turnos a cancelar, com a versao de cada um
     * @param reversedSwaps trocas a desfazer, com o status de cada uma
     */
    public static String of(
            int businessVersion,
            LocalDate effectiveFrom,
            Collection<String> cycleDays,
            Collection<String> cancelled,
            Collection<String> reversedSwaps,
            PublicationPlan plan
    ) {
        String content = Stream.of(
                Stream.of("versao=" + businessVersion, "desde=" + effectiveFrom),
                part("ciclo", cycleDays),
                part("criar", plan.shiftsToCreate()),
                part("cancelar", cancelled),
                part("devolver", plan.shiftsToRestore()),
                part("desfazer", reversedSwaps),
                part("manter", plan.swapsKept())
        ).flatMap(lines -> lines).collect(Collectors.joining("\n"));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponivel", ex);
        }
    }

    private static Stream<String> part(String name, Collection<?> values) {
        return Stream.concat(Stream.of("[" + name + "]"), values.stream().map(String::valueOf).sorted());
    }
}
