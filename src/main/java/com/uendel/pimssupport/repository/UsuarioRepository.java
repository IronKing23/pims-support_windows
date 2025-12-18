package com.uendel.pimssupport.repository;

import com.uendel.pimssupport.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Busca um usuário pelo nome de login (usado no AuthService)
    Optional<Usuario> findByLogin(String login);

    // Verifica se um login já existe (útil para quando criarmos a tela de cadastro de usuários)
    boolean existsByLogin(String login);
}