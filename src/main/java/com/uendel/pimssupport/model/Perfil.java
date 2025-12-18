package com.uendel.pimssupport.model;

public enum Perfil {
    ADMIN("Administrador", "#c0392b"),    // Acesso total
    GESTOR("Gestor", "#2980b9"),          // Relatórios e Gestão
    OPERADOR("Operador", "#27ae60");      // Abertura de OS e Painel

    private final String label;
    private final String corHex;

    Perfil(String label, String corHex) {
        this.label = label;
        this.corHex = corHex;
    }

    public String getLabel() { return label; }
    public String getCorHex() { return corHex; }
}