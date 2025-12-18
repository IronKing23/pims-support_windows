package com.uendel.pimssupport.model;

import com.fasterxml.jackson.annotation.JsonIgnore; // <--- Importante para o Backup
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
public class Maquina {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String numeroFrota; // Ex: 64064

    private String descricao; // Ex: Caminhão com boi

    // Futuramente vamos mudar isso para um objeto do tipo 'Gestor'
    private String gestorResponsavel;

    // Aqui vamos guardar se é "Frente 1", "Safra 2", etc.
    private String frenteTrabalho;

    // Código de cor para o painel (Ex: #FF0000)
    private String statusCor;

    // Campo novo para separar "Safra" de "Diversos"
    private boolean isEquipamentoSafra;

    // --- RELACIONAMENTO PARA O BACKUP (PROTEGIDO) ---
    // Mapeia as ordens que pertencem a esta máquina, mas impede
    // que o Backup entre em loop infinito ao tentar salvar.
    @OneToMany(mappedBy = "maquina")
    @JsonIgnore // <--- A MÁGICA ACONTECE AQUI
    private List<OrdemServico> ordens;
}