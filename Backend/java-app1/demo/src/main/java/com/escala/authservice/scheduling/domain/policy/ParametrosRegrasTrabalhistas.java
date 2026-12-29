package com.escala.authservice.scheduling.domain.policy;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public record ParametrosRegrasTrabalhistas(
        Duration jornadaDiariaPadrao,
        Duration maximoHorasExtrasDiarias,
        Duration jornadaSemanalMaxima,
        Duration jornadaMensalReferencia,
        Duration intervaloIntrajornadaMinimoAcimaSeisHoras,
        Duration intervaloIntrajornadaMaximoAcimaSeisHoras,
        Duration intervaloIntrajornadaMinimoEntreQuatroESeisHoras,
        Duration intervaloInterjornadaMinimo,
        Duration descansoSemanalMinimo,
        int quantidadeFuncionariosParaPontoObrigatorio,
        boolean permitePontoVoluntario,
        boolean permiteEscalaDozePorTrintaESeis,
        List<LimiteSemanal> limitesSemanaisPorVigencia
) {
    /** Limite semanal e repousos exigidos para turnos a partir de uma data. */
    public record LimiteSemanal(LocalDate vigenteDesde, Duration jornadaMaxima, int repousosMinimos) {
    }

    private static final int REPOUSOS_SEMANAIS_PADRAO = 1;

    /**
     * EC 141/2026: 42 h desde 16/12/2026 e 40 h desde 16/12/2027, com dois repousos semanais.
     * Baseado em resumos do texto; excecoes (negociacao coletiva, contratos publicos e regimes
     * diferenciados) dependem de revisao trabalhista (184-ciclo-escala-diaria, PROV-014).
     */
    private static final List<LimiteSemanal> LIMITES_EC_141_2026 = List.of(
            new LimiteSemanal(LocalDate.of(2026, 12, 16), Duration.ofHours(42), 2),
            new LimiteSemanal(LocalDate.of(2027, 12, 16), Duration.ofHours(40), 2)
    );

    public ParametrosRegrasTrabalhistas {
        limitesSemanaisPorVigencia = limitesSemanaisPorVigencia == null ? List.of() : List.copyOf(limitesSemanaisPorVigencia);
    }

    public ParametrosRegrasTrabalhistas(
            Duration jornadaDiariaPadrao,
            Duration maximoHorasExtrasDiarias,
            Duration jornadaSemanalMaxima,
            Duration jornadaMensalReferencia,
            Duration intervaloIntrajornadaMinimoAcimaSeisHoras,
            Duration intervaloIntrajornadaMaximoAcimaSeisHoras,
            Duration intervaloIntrajornadaMinimoEntreQuatroESeisHoras,
            Duration intervaloInterjornadaMinimo,
            Duration descansoSemanalMinimo,
            int quantidadeFuncionariosParaPontoObrigatorio,
            boolean permitePontoVoluntario,
            boolean permiteEscalaDozePorTrintaESeis
    ) {
        this(
                jornadaDiariaPadrao,
                maximoHorasExtrasDiarias,
                jornadaSemanalMaxima,
                jornadaMensalReferencia,
                intervaloIntrajornadaMinimoAcimaSeisHoras,
                intervaloIntrajornadaMaximoAcimaSeisHoras,
                intervaloIntrajornadaMinimoEntreQuatroESeisHoras,
                intervaloInterjornadaMinimo,
                descansoSemanalMinimo,
                quantidadeFuncionariosParaPontoObrigatorio,
                permitePontoVoluntario,
                permiteEscalaDozePorTrintaESeis,
                List.of()
        );
    }

    public ParametrosRegrasTrabalhistas(
            Duration jornadaDiariaPadrao,
            Duration maximoHorasExtrasDiarias,
            Duration intervaloInterjornadaMinimo,
            Duration descansoSemanalMinimo,
            boolean permiteEscalaDozePorTrintaESeis
    ) {
        this(
                jornadaDiariaPadrao,
                maximoHorasExtrasDiarias,
                Duration.ofHours(44),
                Duration.ofHours(220),
                Duration.ofHours(1),
                Duration.ofHours(2),
                Duration.ofMinutes(15),
                intervaloInterjornadaMinimo,
                descansoSemanalMinimo,
                20,
                true,
                permiteEscalaDozePorTrintaESeis
        );
    }

    public static ParametrosRegrasTrabalhistas padraoBrasil() {
        return new ParametrosRegrasTrabalhistas(
                Duration.ofHours(8),
                Duration.ofHours(2),
                Duration.ofHours(44),
                Duration.ofHours(220),
                Duration.ofHours(1),
                Duration.ofHours(2),
                Duration.ofMinutes(15),
                Duration.ofHours(11),
                Duration.ofHours(24),
                20,
                true,
                false,
                LIMITES_EC_141_2026
        );
    }

    /** Limite semanal e repousos vigentes na data do turno. */
    public LimiteSemanal limiteSemanalEm(LocalDate data) {
        return limitesSemanaisPorVigencia.stream()
                .filter(limite -> !data.isBefore(limite.vigenteDesde()))
                .max(Comparator.comparing(LimiteSemanal::vigenteDesde))
                .orElseGet(() -> new LimiteSemanal(LocalDate.MIN, jornadaSemanalMaxima, REPOUSOS_SEMANAIS_PADRAO));
    }

    /**
     * Horas de trabalho sem o intervalo. Sem intervalo informado, desconta o minimo legal da jornada
     * acima de seis horas, porque a escala diaria ainda nao guarda esse dado.
     */
    public Duration duracaoSemIntervalo(JornadaPlanejada jornada) {
        return jornada.intervaloIntrajornada() != null
                ? jornada.duracao().minus(jornada.intervaloIntrajornada())
                : semIntervaloMinimo(jornada.duracao());
    }

    public Duration semIntervaloMinimo(Duration duracao) {
        return duracao.compareTo(Duration.ofHours(6)) > 0
                ? duracao.minus(intervaloIntrajornadaMinimoAcimaSeisHoras)
                : duracao;
    }

    public Duration jornadaDiariaMaximaComHoraExtra() {
        return jornadaDiariaPadrao.plus(maximoHorasExtrasDiarias);
    }

    public boolean exigeControlePonto(int quantidadeFuncionarios) {
        return quantidadeFuncionarios > quantidadeFuncionariosParaPontoObrigatorio;
    }
}
