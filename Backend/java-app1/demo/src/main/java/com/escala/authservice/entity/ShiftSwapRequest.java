package com.escala.authservice.entity;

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
import java.time.OffsetDateTime;

@Entity
@Table(
        name = "shift_swap_requests",
        indexes = {
                @Index(name = "idx_shift_swap_requester_status_created", columnList = "requester_id, status, createdAt"),
                @Index(name = "idx_shift_swap_original_shift", columnList = "original_shift_id")
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShiftSwapRequest {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false)
    private Employee requester;

    @ManyToOne(optional = false)
    private WorkShift originalShift;

    private LocalDate compensationDate;

    /** Turno criado ao aprovar a troca. */
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    private WorkShift compensationShift;

    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    private ScheduleCyclePublication cancelledByPublication;

    @Enumerated(EnumType.STRING)
    private SwapStatus statusBeforeCancellation;

    private String cancellationReason;

    @Version
    private Long version;

    private String comments;

    private String adminComments;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SwapStatus status = SwapStatus.PENDING;

    @Builder.Default
    private OffsetDateTime createdAt = OffsetDateTime.now();

    private OffsetDateTime decidedAt;

    /** Ultima alteracao, gravada pelo banco (gatilho tg_set_changed_at). */
    @EqualsAndHashCode.Exclude
    @Column(insertable = false, updatable = false)
    private OffsetDateTime changedAt;
}
