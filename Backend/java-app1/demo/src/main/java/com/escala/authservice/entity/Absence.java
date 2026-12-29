package com.escala.authservice.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@org.hibernate.annotations.Filter(name = "tenantFilter", condition = "company_id = :tenantId")
@Table(name = "absences")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Absence {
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
    private LocalDate absenceDate;

    private String reason;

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
