package com.escala.authservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Versao publicada de um ciclo mensal, com o resultado da gravacao na escala diaria. */
@Entity
@org.hibernate.annotations.Filter(name = "tenantFilter", condition = "company_id = :tenantId")
@Table(
        name = "schedule_cycle_publications",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_schedule_cycle_publication_version", columnNames = {"cycle_id", "businessVersion"}),
        indexes = @Index(name = "idx_schedule_cycle_publications_company", columnList = "company_id")
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleCyclePublication {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Company company;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private ScheduleCycle cycle;

    @Column(nullable = false)
    private int businessVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private CyclePublicationStatus status;

    /** Primeiro dia alcancado: os anteriores nao foram alterados. */
    @Column(nullable = false)
    private LocalDate effectiveFrom;

    @Column(nullable = false)
    private OffsetDateTime publishedAt;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User publishedBy;

    /** Fim da gravacao no relogio do banco. O que mudou depois impede desfazer a publicacao. */
    private OffsetDateTime appliedAt;

    @Column(nullable = false)
    private int createdShifts;

    @Column(nullable = false)
    private int cancelledShifts;

    @Column(nullable = false)
    private int cancelledSwaps;

    @Column(nullable = false)
    private int keptSwaps;
}
