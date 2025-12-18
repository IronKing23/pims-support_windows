package com.uendel.pimssupport.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
public class FrenteTrabalho {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String nome; // Ex: "Safra 2025", "Oficina"

    private String corHex; // Ex: "#FF0000" para vermelho

    private String nomeGestor; // O responsável por essa área
}