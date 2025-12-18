package com.uendel.pimssupport.repository;

import com.uendel.pimssupport.model.HistoricoOS;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HistoricoOSRepository extends JpaRepository<HistoricoOS, Long> {
    // Não precisa de métodos extras por enquanto
}