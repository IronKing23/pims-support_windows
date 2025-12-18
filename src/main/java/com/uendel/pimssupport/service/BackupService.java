package com.uendel.pimssupport.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.uendel.pimssupport.model.*;
import com.uendel.pimssupport.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BackupService {

    @Autowired private MaquinaRepository maquinaRepo;
    @Autowired private OrdemServicoRepository osRepo;
    @Autowired private LocalTrabalhoRepository localRepo;
    @Autowired private FrenteTrabalhoRepository frenteRepo;
    @Autowired private TipoAtendimentoService tipoService;
    @Autowired private UsuarioRepository usuarioRepo;

    @PersistenceContext
    private EntityManager entityManager;

    // --- NOVIDADE: Gerenciador Manual de Transações ---
    @Autowired private PlatformTransactionManager transactionManager;

    public static class DadosBackup {
        public LocalDateTime dataGeracao;
        public String versaoSistema = "1.0";
        public List<Maquina> maquinas;
        public List<LocalTrabalho> locais;
        public List<FrenteTrabalho> frentes;
        public List<TipoAtendimento> tiposAtendimento;
        public List<Usuario> usuarios;
        public List<OrdemServico> ordensServico;
    }

    public void realizarBackup(File arquivoDestino) throws Exception {
        DadosBackup dados = new DadosBackup();
        dados.dataGeracao = LocalDateTime.now();
        entityManager.clear(); // Garante leitura limpa

        dados.maquinas = maquinaRepo.findAll();
        dados.locais = localRepo.findAll();
        dados.frentes = frenteRepo.findAll();
        dados.tiposAtendimento = tipoService.listarTodos();
        dados.usuarios = usuarioRepo.findAll();
        dados.ordensServico = osRepo.findAll();

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);

        mapper.writeValue(arquivoDestino, dados);
    }

    // --- REMOVIDO O @Transactional GERAL DAQUI ---
    // Removemos para poder controlar as transações manualmente (Delete separado do Insert)
    public void restaurarBackup(File arquivoOrigem) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        DadosBackup dados = mapper.readValue(arquivoOrigem, DadosBackup.class);
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        // =================================================================================
        // ETAPA 1: LIMPEZA (Transação A)
        // Ocorre em uma transação isolada. Quando terminar, o banco estará VAZIO e COMITADO.
        // =================================================================================
        transactionTemplate.execute(status -> {
            limparBancoDeDados();
            return null;
        });

        // Limpa a memória do EntityManager entre as transações para evitar o "StaleObject"
        entityManager.clear();

        // =================================================================================
        // ETAPA 2: RESTAURAÇÃO (Transação B)
        // Começa uma nova transação do zero. O banco está limpo e o Hibernate não tem memória velha.
        // =================================================================================
        transactionTemplate.execute(status -> {
            restaurarDados(dados);
            return null;
        });
    }

    private void limparBancoDeDados() {
        // Desliga integridade
        entityManager.createNativeQuery("SET REFERENTIAL_INTEGRITY FALSE").executeUpdate();

        try {
            // Tenta apagar com as duas variações de nome para garantir
            try { entityManager.createNativeQuery("DELETE FROM HISTORICOOS").executeUpdate(); } catch (Exception ignored) {}
            try { entityManager.createNativeQuery("DELETE FROM historico_os").executeUpdate(); } catch (Exception ignored) {}

            entityManager.createNativeQuery("DELETE FROM ordem_servico").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM maquina").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM local_trabalho").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM frente_trabalho").executeUpdate();
            // entityManager.createNativeQuery("DELETE FROM usuario").executeUpdate();

            entityManager.flush();
        } finally {
            // Religa integridade
            entityManager.createNativeQuery("SET REFERENTIAL_INTEGRITY TRUE").executeUpdate();
        }
    }

    private void restaurarDados(DadosBackup dados) {
        // Cadastros Pais
        if (dados.maquinas != null && !dados.maquinas.isEmpty()) maquinaRepo.saveAll(dados.maquinas);
        if (dados.locais != null && !dados.locais.isEmpty()) localRepo.saveAll(dados.locais);
        if (dados.frentes != null && !dados.frentes.isEmpty()) frenteRepo.saveAll(dados.frentes);
        // if (dados.tiposAtendimento != null) tipoService.salvarTodos(dados.tiposAtendimento);

        if (dados.usuarios != null) {
            for (Usuario u : dados.usuarios) {
                if (!usuarioRepo.existsByLogin(u.getLogin())) {
                    usuarioRepo.save(u);
                }
            }
        }

        entityManager.flush(); // Garante IDs dos pais

        // Filhos
        if (dados.ordensServico != null && !dados.ordensServico.isEmpty()) {
            osRepo.saveAll(dados.ordensServico);
        }
    }
}