package com.escala.authservice.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@org.hibernate.annotations.Filter(name = "tenantFilter", condition = "company_id = :tenantId")
@Table(
        name = "schedule_validation_acknowledgements",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_schedule_validation_ack_cycle_alert",
                        columnNames = {"cycle_id", "alertId"}
                )
        },
        indexes = {
                @Index(name = "idx_schedule_validation_ack_cycle", columnList = "cycle_id"),
                @Index(name = "idx_schedule_validation_ack_cycle_rule", columnList = "cycle_id, severity, ruleCode")
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleValidationAcknowledgement {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true, updatable = false)
    @Builder.Default
    private UUID publicId = UUID.randomUUID();

    /** Empresa gravada na criacao; nao acompanha mudancas posteriores. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "company_id", nullable = false, updatable = false)
    private Company company;

    @ManyToOne(optional = false)
    private ScheduleCycle cycle;

    @Column(nullable = false)
    private String alertId;

    @Column(nullable = false)
    private String ruleCode;

    @Column(nullable = false)
    private String severity;

    @ManyToOne(optional = false)
    private User acknowledgedBy;

    private String reason;

    @Column(nullable = false)
    private OffsetDateTime acknowledgedAt;

    @Version
    private Long version;

    @PrePersist
    void prePersist() {
        if (company == null && cycle != null) {
            company = cycle.getCompany();
        }
        if (publicId == null) {
            publicId = UUID.randomUUID();
        }
        if (acknowledgedAt == null) {
            acknowledgedAt = OffsetDateTime.now();
        }
    }
}
