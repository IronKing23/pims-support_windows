package com.uendel.pimssupport.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
public class OrdemServico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // --- DATAS ---
    private LocalDateTime dataAbertura;
    private LocalDateTime dataFechamento;

    // --- VÍNCULOS ---
    @ManyToOne
    private Maquina maquina;

    @ManyToOne
    private LocalTrabalho local;

    @ManyToOne
    private FrenteTrabalho frenteTrabalho;

    @ManyToOne
    private TipoAtendimento tipoAtendimento;

    @ManyToOne
    private Funcionario mecanicoResponsavel;

    // --- DADOS ---
    private String gestorNaEpoca;

    @Enumerated(EnumType.STRING)
    private TipoManutencao tipo;

    private String numeroOS;
    private String solicitante;

    @Column(length = 5000)
    private String descricaoProblema;

    @Enumerated(EnumType.STRING)
    private StatusOrdem status;

    @Enumerated(EnumType.STRING)
    private Prioridade prioridade;

    // --- CAMPO NOVO (Para mostrar na lista) ---
    private String motivoPausa;

    // --- HISTÓRICO ---
    // Ajustado para 'mappedBy' para funcionar corretamente com o HistoricoOS.java
    // orphanRemoval = true garante que se remover do histórico, apaga do banco
    @OneToMany(mappedBy = "ordemServico", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<HistoricoOS> historico = new ArrayList<>();

    // --- MÉTODO AUXILIAR CORRIGIDO ---
    public void adicionarHistorico(String acao, String observacao, StatusOrdem statusNovo) {
        // CORREÇÃO: O construtor do HistoricoOS espera (String, String, StatusOrdem, OrdemServico)
        // Antes estava passando (..., ..., status, status) o que gerava o erro.
        // Agora passamos 'this' como último argumento.

        HistoricoOS evento = new HistoricoOS(acao, observacao, statusNovo, this);

        this.historico.add(evento);
        this.status = statusNovo;
    }

    // Sobrecarga útil para quando não houver mudança de status (apenas registro)
    public void adicionarHistorico(String acao, String observacao) {
        HistoricoOS evento = new HistoricoOS(acao, observacao, this.status, this);
        this.historico.add(evento);
    }
}