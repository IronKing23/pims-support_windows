package com.uendel.pimssupport.repository;

import com.uendel.pimssupport.model.TipoAtendimento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TipoAtendimentoRepository extends JpaRepository<TipoAtendimento, Long> {
    boolean existsByCodigo(String codigo);
}