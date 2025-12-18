package com.uendel.pimssupport.repository;

import com.uendel.pimssupport.model.FrenteTrabalho;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FrenteTrabalhoRepository extends JpaRepository<FrenteTrabalho, Long> {
    boolean existsByNome(String nome);

    Optional<FrenteTrabalho> findByNome(String nome);
}