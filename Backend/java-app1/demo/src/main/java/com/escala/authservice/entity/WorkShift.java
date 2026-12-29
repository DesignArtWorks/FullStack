package com.escala.authservice.entity;

import com.escala.authservice.scheduling.domain.enums.PadraoEscala;
import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDate;
import java.util.UUID;
import java.time.LocalTime;
import java.time.OffsetDateTime;

@Entity
@org.hibernate.annotations.Filter(name = "tenantFilter", condition = "company_id = :tenantId")
@Table(
        name = "work_shifts",
        indexes = {
                @Index(name = "idx_work_shifts_emp_date_status", columnList = "employee_id, shiftDate, status")
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkShift {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @GeneratedValue
    private UUID id;

    /** Empresa gravada na criacao; nao acompanha mudancas posteriores. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "company_id", nullable = false, updatable = false)
    private Company company;

    @ManyToOne(optional = false)
    private Employee employee;

    @Column(nullable = false)
    private LocalDate shiftDate;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ShiftStatus status = ShiftStatus.SCHEDULED;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private WorkMode workMode = WorkMode.PRESENCIAL;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private PadraoEscala padraoEscala = PadraoEscala.COMUM;

    private String notes;

    /** Ciclo mensal que originou o turno. Nulo em turnos avulsos ou gerados fora do ciclo. */
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    private ScheduleCycle scheduleCycle;

    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    private ScheduleCyclePublication cyclePublication;

    /** Publicacao que substituiu este turno. O turno sai da escala vigente e fica no historico. */
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    private ScheduleCyclePublication cancelledByPublication;

    @Enumerated(EnumType.STRING)
    private ShiftStatus statusBeforeCancellation;

    @Version
    private Long version;

    /** Ultima alteracao, gravada pelo banco (gatilho tg_set_changed_at). */
    @EqualsAndHashCode.Exclude
    @Column(insertable = false, updatable = false)
    private OffsetDateTime changedAt;

    @PrePersist
    void deriveCompany() {
        if (company == null && employee != null) {
            company = employee.getCompany();
        }
    }
}
