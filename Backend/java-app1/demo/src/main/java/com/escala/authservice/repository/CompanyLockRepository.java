package com.escala.authservice.repository;

import com.escala.authservice.entity.Company;

import java.util.Optional;
import java.util.UUID;

public interface CompanyLockRepository {
    /**
     * Serializa operacoes que contam e consomem limites do plano (SELECT ... FOR UPDATE); exige transacao.
     * Recarrega a empresa, para que plano e trial reflitam o que foi commitado enquanto se esperava a trava.
     */
    Optional<Company> lockById(UUID id);
}
