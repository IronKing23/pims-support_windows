package com.uendel.pimssupport.repository;

import com.uendel.pimssupport.model.Maquina;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MaquinaRepository extends JpaRepository<Maquina, Long> {

    // 1. Verifica se já existe (Para evitar duplicidade no cadastro)
    boolean existsByNumeroFrota(String numeroFrota);

    // 2. Busca uma máquina específica pelo número (Usado na aba "Individual" para editar)
    Optional<Maquina> findByNumeroFrota(String numeroFrota);

    // 3. Verifica se existe alguma máquina nesta frente (Usado para bloquear a exclusão de áreas em uso)
    boolean existsByFrenteTrabalho(String frenteTrabalho);

    // 4. Busca todas as máquinas de um gestor (Usado na aba "Lote" para migrar gestores)
    List<Maquina> findByGestorResponsavel(String gestorResponsavel);
}