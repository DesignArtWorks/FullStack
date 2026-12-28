package com.escala.authservice.repository;

import com.escala.authservice.entity.Company;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
class CompanyLockRepositoryImpl implements CompanyLockRepository {
    private final EntityManager entityManager;

    @Override
    public Optional<Company> lockById(UUID id) {
        Company company = entityManager.find(Company.class, id);
        if (company == null) {
            return Optional.empty();
        }
        // Uma consulta com lock nao atualiza a instancia ja gerenciada; o refresh trava e recarrega.
        entityManager.refresh(company, LockModeType.PESSIMISTIC_WRITE);
        return Optional.of(company);
    }
}
