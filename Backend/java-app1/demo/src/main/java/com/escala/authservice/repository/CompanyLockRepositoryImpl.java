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
        Optional<Company> locked = entityManager
                .createQuery("select c from Company c where c.id = :id", Company.class)
                .setParameter("id", id)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream()
                .findFirst();
        // A consulta trava so a linha da empresa, mas nao atualiza a instancia ja gerenciada. O refresh vem
        // separado e sem lock: com lock, o cascade travaria tambem o endereco e abriria caminho para deadlock.
        locked.ifPresent(entityManager::refresh);
        return locked;
    }
}
