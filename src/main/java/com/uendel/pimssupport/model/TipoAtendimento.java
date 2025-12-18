package com.uendel.pimssupport.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
public class TipoAtendimento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String codigo; // Ex: "1", "2", "EL-01"

    private String descricao; // Ex: "MECÂNICA PESADA", "BORRACHARIA"

    private String corHex; // Ex: "#FF0000"
}