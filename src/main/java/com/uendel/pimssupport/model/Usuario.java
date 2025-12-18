package com.uendel.pimssupport.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;

@Entity
@Data
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String login;

    private String nomeCompleto;
    private String senha;

    @Enumerated(EnumType.STRING)
    private Perfil perfil;

    private boolean ativo = true;
    private boolean primeiroAcesso = true;

    // --- NOVA LISTA DE PERMISSÕES ---
    // FetchType.EAGER carrega as permissões junto com o usuário para não dar erro ao montar o menu
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "usuario_permissoes", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "permissao")
    private Set<String> acessos = new HashSet<>();

    // Helper para verificar acesso rápido
    public boolean temAcesso(String permissao) {
        // Admins sempre têm acesso a tudo
        if (this.perfil == Perfil.ADMIN) return true;
        return acessos != null && acessos.contains(permissao);
    }
}