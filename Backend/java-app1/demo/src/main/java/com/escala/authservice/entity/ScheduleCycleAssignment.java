package com.escala.authservice.entity;

import com.escala.authservice.scheduling.domain.enums.ModalidadeTrabalho;
import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@org.hibernate.annotations.Filter(name = "tenantFilter", condition = "company_id = :tenantId")
@Table(
        name = "schedule_cycle_assignments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_schedule_cycle_assignment_employee_date",
                        columnNames = {"cycle_id", "employee_id", "assignmentDate"}
                )
        },
        indexes = {
                @Index(name = "idx_schedule_cycle_assignments_cycle_date", columnList = "cycle_id, assignmentDate"),
                @Index(name = "idx_schedule_cycle_assignments_public_id", columnList = "publicId"),
                @Index(name = "idx_schedule_cycle_assignments_company_employee_date", columnList = "company_id, employee_id, assignmentDate")
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleCycleAssignment {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true, updatable = false)
    @Builder.Default
    private UUID publicId = UUID.randomUUID();

    @ManyToOne(optional = false)
    private ScheduleCycle cycle;

    @ManyToOne(optional = false)
    private Company company;

    @ManyToOne(optional = false)
    private Employee employee;

    @Column(nullable = false)
    private LocalDate assignmentDate;

    @Column(nullable = false)
    private String legendCode;

    @Column(nullable = false)
    private String legendLabel;

    @Column(nullable = false)
    private String legendImpact;

    @Column(nullable = false)
    private long plannedMinutes;

    /** Ajuste do dia. Quando nulo, vale o horario padrao do ciclo. */
    private LocalTime startTime;

    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ModalidadeTrabalho modality = ModalidadeTrabalho.PRESENCIAL;

    @Version
    private Long version;

    @PrePersist
    void prePersist() {
        if (publicId == null) {
            publicId = UUID.randomUUID();
        }
    }
}
