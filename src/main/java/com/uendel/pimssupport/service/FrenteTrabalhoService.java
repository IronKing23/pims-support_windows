package com.uendel.pimssupport.service;

import com.uendel.pimssupport.model.FrenteTrabalho;
import com.uendel.pimssupport.repository.FrenteTrabalhoRepository;
import com.uendel.pimssupport.repository.MaquinaRepository; // Importe o Repo de Máquinas
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class FrenteTrabalhoService {

    @Autowired
    private FrenteTrabalhoRepository repository;

    @Autowired
    private MaquinaRepository maquinaRepository; // 1. Injetamos o repositório de máquinas

    public FrenteTrabalho salvar(FrenteTrabalho frente) throws Exception {
        if (frente.getId() == null) {
            if (repository.existsByNome(frente.getNome())) {
                throw new Exception("Já existe uma área com este nome!");
            }
        }
        return repository.save(frente);
    }

    // --- 2. MÉTODO DELETAR COM PROTEÇÃO ---
    public void deletar(Long id) throws Exception {
        // Primeiro, buscamos a frente para saber o nome dela
        Optional<FrenteTrabalho> frenteOpt = repository.findById(id);

        if (frenteOpt.isPresent()) {
            FrenteTrabalho frente = frenteOpt.get();

            // VERIFICAÇÃO DE SEGURANÇA:
            // Pergunta se tem máquina nessa frente
            if (maquinaRepository.existsByFrenteTrabalho(frente.getNome())) {
                // Se tiver, LANÇA ERRO e impede a exclusão
                throw new Exception("NEGADO: Existem máquinas vinculadas à área '" + frente.getNome() + "'. Mova as máquinas antes de excluir.");
            }

            // Se estiver vazia, pode apagar
            repository.deleteById(id);
        } else {
            throw new Exception("Área não encontrada para exclusão.");
        }
    }

    public List<FrenteTrabalho> listarTodas() {
        return repository.findAll();
    }

    public void criarPadroesSeVazio() {
        if (repository.count() == 0) {
            repository.save(new FrenteTrabalho(null, "Oficina", "#e74c3c", "Manutenção"));
            repository.save(new FrenteTrabalho(null, "Pátio", "#95a5a6", "Logística"));
        }
    }
}