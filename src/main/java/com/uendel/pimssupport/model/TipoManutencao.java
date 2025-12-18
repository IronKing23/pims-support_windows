package com.uendel.pimssupport.model;

public enum TipoManutencao {
    PARADA_OFICINA("Parada por Manutenção"),
    TRABALHANDO("Trabalhando (Pendência)");

    private final String descricao;

    TipoManutencao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    // Sobrescreve o toString para que os ComboBoxes mostrem o texto bonito automaticamente
    @Override
    public String toString() {
        return descricao;
    }
}