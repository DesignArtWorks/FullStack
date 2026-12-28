package com.escala.authservice.entity;

import com.escala.authservice.scheduling.domain.enums.ModalidadeTrabalho;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** Dia copiado do ciclo no momento da publicacao. Nao muda durante a retificacao. */
@Entity
@org.hibernate.annotations.Filter(name = "tenantFilter", condition = "company_id = :tenantId")
@Table(
        name = "schedule_cycle_publication_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_schedule_cycle_publication_item",
                columnNames = {"publication_id", "employee_id", "assignmentDate"}),
        indexes = @Index(
                name = "idx_schedule_cycle_publication_items_employee_date",
                columnList = "company_id, employee_id, assignmentDate")
)
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleCyclePublicationItem {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Company company;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private ScheduleCyclePublication publication;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModalidadeTrabalho modality;

    private LocalTime startTime;

    private LocalTime endTime;
}
