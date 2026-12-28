package com.escala.authservice.repository;

import com.escala.authservice.entity.CyclePublicationStatus;
import com.escala.authservice.entity.ScheduleCyclePublication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ScheduleCyclePublicationRepository extends JpaRepository<ScheduleCyclePublication, UUID> {
    Optional<ScheduleCyclePublication> findByCompanyIdAndCycleIdAndStatus(
            UUID companyId, UUID cycleId, CyclePublicationStatus status);
}
