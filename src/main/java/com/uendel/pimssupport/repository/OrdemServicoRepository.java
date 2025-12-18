package com.uendel.pimssupport.repository;

import com.uendel.pimssupport.model.Maquina;
import com.uendel.pimssupport.model.OrdemServico;
import com.uendel.pimssupport.model.StatusOrdem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;

@Repository
public interface OrdemServicoRepository extends JpaRepository<OrdemServico, Long> {

    boolean existsByNumeroOS(String numeroOS);

    // --- NOVO MÉTODO ---
    // Busca a primeira OS dessa máquina cujo status NÃO esteja na lista de "finalizados"
    Optional<OrdemServico> findFirstByMaquinaAndStatusNotIn(Maquina maquina, Collection<StatusOrdem> statusFinalizados);
}