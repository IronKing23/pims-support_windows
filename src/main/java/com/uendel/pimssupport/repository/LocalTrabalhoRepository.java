package com.uendel.pimssupport.repository;

import com.uendel.pimssupport.model.LocalTrabalho;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface LocalTrabalhoRepository extends JpaRepository<LocalTrabalho, Long> {
    boolean existsByCodigo(String codigo);
    Optional<LocalTrabalho> findByCodigo(String codigo);
}