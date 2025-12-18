package com.uendel.pimssupport.model;

import com.fasterxml.jackson.annotation.JsonIgnore; // Import necessário
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Entity
@Table(name = "historico_os")
public class HistoricoOS {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime dataEvento;

    @Column(nullable = false)
    private String titulo;

    @Column(length = 1000) // Permite textos longos
    private String detalhe;

    // Armazena o status que a OS tinha neste momento (Snapshot)
    @Enumerated(EnumType.STRING)
    private StatusOrdem statusNoMomento;

    // --- CORREÇÃO APLICADA AQUI ---
    // O @JsonIgnore impede que o backup entre em loop infinito (OS -> Historico -> OS...)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "os_id", nullable = false)
    @JsonIgnore // <--- AQUI ESTÁ A CORREÇÃO
    private OrdemServico ordemServico;

    // --- CONSTRUTORES ---

    public HistoricoOS() {
        this.dataEvento = LocalDateTime.now();
    }

    // Construtor utilitário simples
    public HistoricoOS(String titulo, String detalhe, OrdemServico os) {
        this.dataEvento = LocalDateTime.now();
        this.titulo = titulo;
        this.detalhe = detalhe;
        this.ordemServico = os;
    }

    // Construtor completo (incluindo Status)
    public HistoricoOS(String titulo, String detalhe, StatusOrdem status, OrdemServico os) {
        this.dataEvento = LocalDateTime.now();
        this.titulo = titulo;
        this.detalhe = detalhe;
        this.statusNoMomento = status;
        this.ordemServico = os;
    }

    // --- GETTERS E SETTERS ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDateTime getDataEvento() { return dataEvento; }
    public void setDataEvento(LocalDateTime dataEvento) { this.dataEvento = dataEvento; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDetalhe() { return detalhe; }
    public void setDetalhe(String detalhe) { this.detalhe = detalhe; }

    public OrdemServico getOrdemServico() { return ordemServico; }
    public void setOrdemServico(OrdemServico ordemServico) { this.ordemServico = ordemServico; }

    public StatusOrdem getStatusNoMomento() { return statusNoMomento; }
    public void setStatusNoMomento(StatusOrdem statusNoMomento) { this.statusNoMomento = statusNoMomento; }

    // --- VISUALIZAÇÃO NA LISTA (UI) ---
    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM HH:mm");
        String dataStr = (dataEvento != null) ? dataEvento.format(fmt) : "--/-- --:--";

        return String.format("📅 %s | %s: %s",
                dataStr,
                titulo,
                detalhe != null ? detalhe : "");
    }
}