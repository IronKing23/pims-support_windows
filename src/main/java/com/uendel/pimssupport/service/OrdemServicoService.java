package com.uendel.pimssupport.service;

import com.uendel.pimssupport.model.HistoricoOS;
import com.uendel.pimssupport.model.OrdemServico;
import com.uendel.pimssupport.model.StatusOrdem;
import com.uendel.pimssupport.model.TipoManutencao;
import com.uendel.pimssupport.repository.OrdemServicoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
public class OrdemServicoService {

    @Autowired
    private OrdemServicoRepository repository;

    @Autowired
    private MaquinaService maquinaService;

    // --- LISTAGEM ---
    public List<OrdemServico> listarTodas() {
        return repository.findAll();
    }

    // --- BUSCA POR ID (CORREÇÃO DO ERRO DE PDF) ---
    public OrdemServico buscarPorId(Long id) {
        return repository.findById(id).orElse(null);
    }

    // --- ATUALIZAR DADOS (EDIÇÃO COM MOVIMENTAÇÃO DE FROTA) ---
    @Transactional
    public OrdemServico atualizarDados(OrdemServico os) {
        // 1. Verifica se precisa mover a máquina (Sincronia com Drag & Drop / Edição)
        if (os.getMaquina() != null && os.getFrenteTrabalho() != null) {
            String frenteAtualMaquina = os.getMaquina().getFrenteTrabalho();
            String frenteNovaOS = os.getFrenteTrabalho().getNome();

            // Se a frente na OS for diferente da frente atual da máquina, atualiza o cadastro da máquina
            if (frenteAtualMaquina == null || !frenteAtualMaquina.equals(frenteNovaOS)) {
                // Move a máquina para a nova frente
                maquinaService.atualizarFrenteTrabalho(os.getMaquina().getNumeroFrota(), frenteNovaOS);
                // Atualiza a cor visual da máquina para combinar com a nova frente
                maquinaService.atualizarCorDaMaquina(os.getMaquina().getNumeroFrota(), os.getFrenteTrabalho().getCorHex());
            }
        }

        // 2. Registra histórico de que houve edição manual
        // Nota: Assumindo que seu Model OrdemServico tem este método helper.
        // Se não tiver, use a lógica de criar new HistoricoOS() manualmente.
        adicionarHistoricoInterno(os, "Edição de Dados", "Atualização manual de cadastro/frente");

        return repository.save(os);
    }

    // --- MUDANÇA DE STATUS (FLUXO DE TRABALHO) ---
    @Transactional
    public OrdemServico mudarStatus(OrdemServico os, StatusOrdem novoStatus, String observacao) {
        StatusOrdem statusAnterior = os.getStatus();

        // 1. Registra histórico
        String acao = "Status: " + statusAnterior + " -> " + novoStatus;
        adicionarHistoricoInterno(os, acao, observacao);

        // 2. Troca status
        os.setStatus(novoStatus);

        // 3. Lógica do Motivo de Pausa (Para aparecer na lista visualmente)
        if (novoStatus == StatusOrdem.AGUARDANDO_PECAS) {
            // A observação geralmente vem como "Motivo: Falta Peça". Removemos o prefixo se existir.
            String motivoLimpo = observacao.replace("Motivo: ", "");
            os.setMotivoPausa(motivoLimpo);
        } else {
            // Se saiu do status de aguardando (foi pra Play ou Concluir), limpa o motivo
            os.setMotivoPausa(null);
        }

        // 4. Lógica de Fechamento (Data Fim)
        if (novoStatus == StatusOrdem.CONCLUIDA || novoStatus == StatusOrdem.CANCELADA) {
            os.setDataFechamento(LocalDateTime.now());
        } else {
            // Caso reabra uma OS fechada por engano
            os.setDataFechamento(null);
        }

        return repository.save(os);
    }

    // --- ABERTURA DE NOVA OS (COM REDUNDÂNCIA INTELIGENTE) ---
    @Transactional
    public OrdemServico abrirOS(OrdemServico novaOS) throws Exception {
        // 1. Validações básicas
        if (novaOS.getMaquina() == null) throw new Exception("Selecione uma máquina!");
        if (novaOS.getLocal() == null) throw new Exception("Selecione o local!");
        if (novaOS.getFrenteTrabalho() == null) throw new Exception("Selecione a Frente de Trabalho!");

        // 2. MOVIMENTAÇÃO AUTOMÁTICA INICIAL
        String frenteAtualMaquina = novaOS.getMaquina().getFrenteTrabalho();
        String frenteNovaOS = novaOS.getFrenteTrabalho().getNome();

        if (frenteAtualMaquina == null || !frenteAtualMaquina.equals(frenteNovaOS)) {
            maquinaService.atualizarFrenteTrabalho(novaOS.getMaquina().getNumeroFrota(), frenteNovaOS);
            maquinaService.atualizarCorDaMaquina(novaOS.getMaquina().getNumeroFrota(), novaOS.getFrenteTrabalho().getCorHex());
        }

        // 3. REGRA DE REDUNDÂNCIA (Evitar Duplicidade)
        List<StatusOrdem> statusFinalizados = Arrays.asList(StatusOrdem.CONCLUIDA, StatusOrdem.CANCELADA);
        Optional<OrdemServico> osExistenteOpt = repository.findFirstByMaquinaAndStatusNotIn(novaOS.getMaquina(), statusFinalizados);

        if (osExistenteOpt.isPresent()) {
            // --- CENÁRIO: ATUALIZAÇÃO (MERGE) ---
            OrdemServico osExistente = osExistenteOpt.get();

            String historico = "\n" +
                    "--- ➕ NOVA SOLICITAÇÃO (" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM HH:mm")) + ") ---\n" +
                    "Solicitante: " + (novaOS.getSolicitante() != null ? novaOS.getSolicitante() : "N/A") + "\n" +
                    "Local: " + novaOS.getLocal().getDescricao() + "\n" +
                    "Relato: " + novaOS.getDescricaoProblema();

            // Adiciona ao histórico do sistema também
            adicionarHistoricoInterno(osExistente, "Nova Solicitação Agrupada", "Local: " + novaOS.getLocal().getDescricao());

            // Soma a descrição antiga com a nova
            osExistente.setDescricaoProblema(osExistente.getDescricaoProblema() + historico);

            // Atualiza local e frente para o mais recente
            osExistente.setLocal(novaOS.getLocal());
            osExistente.setFrenteTrabalho(novaOS.getFrenteTrabalho());

            // Se a nova solicitação for "PARADA" e a antiga era "TRABALHANDO", a prioridade sobe (vira Parada)
            if (novaOS.getTipo() == TipoManutencao.PARADA_OFICINA) {
                osExistente.setTipo(TipoManutencao.PARADA_OFICINA);
                // Se virou parada, talvez queira atualizar o número da OS física se foi informado
                if (novaOS.getNumeroOS() != null && !novaOS.getNumeroOS().startsWith("PEND-")) {
                    osExistente.setNumeroOS(novaOS.getNumeroOS());
                }
            }

            return repository.save(osExistente); // Retorna a antiga atualizada

        } else {
            // --- CENÁRIO: NOVA ABERTURA ---

            if (novaOS.getTipo() == TipoManutencao.TRABALHANDO) {
                // Gera número automático para pendência
                String auto = "PEND-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMdd-HHmm"));
                novaOS.setNumeroOS(auto);
            } else {
                // Valida número manual para parada
                if (novaOS.getNumeroOS() == null || novaOS.getNumeroOS().trim().isEmpty()) {
                    throw new Exception("Informe o Número da OS física!");
                }
                if (repository.existsByNumeroOS(novaOS.getNumeroOS())) {
                    throw new Exception("Já existe uma OS com o número " + novaOS.getNumeroOS());
                }
            }

            // Histórico inicial
            adicionarHistoricoInterno(novaOS, "Abertura de OS", "Ordem registrada no sistema.");

            return repository.save(novaOS);
        }
    }

    // --- DELETAR (USADO NA GESTÃO) ---
    @Transactional
    public void deletar(Long id) {
        repository.deleteById(id);
    }

    // --- HELPER PARA HISTÓRICO (GARANTIA) ---
    private void adicionarHistoricoInterno(OrdemServico os, String titulo, String detalhe) {
        try {
            // Tenta usar o método do modelo se existir
            // os.adicionarHistorico(titulo, detalhe, os.getStatus());

            // Caso contrário, cria manualmente para garantir
            HistoricoOS hist = new HistoricoOS();
            hist.setDataEvento(LocalDateTime.now());
            hist.setTitulo(titulo);
            hist.setDetalhe(detalhe);
            hist.setOrdemServico(os);

            os.getHistorico().add(hist);
        } catch (Exception e) {
            System.err.println("Erro ao salvar histórico: " + e.getMessage());
        }
    }
}