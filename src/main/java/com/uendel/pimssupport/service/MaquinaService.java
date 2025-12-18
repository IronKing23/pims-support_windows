package com.uendel.pimssupport.service;

import com.uendel.pimssupport.model.Maquina;
import com.uendel.pimssupport.repository.MaquinaRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.util.*;

@Service
public class MaquinaService {

    @Autowired
    private MaquinaRepository maquinaRepository;

    // --- SALVAR (INDIVIDUAL) ---
    public Maquina salvarMaquina(Maquina maquina) throws Exception {
        // Regra: Se for criação nova (ID null) e a frota já existe, impede.
        // Se tiver ID, é edição, então o save() atua como update.
        if (maquina.getId() == null && maquinaRepository.existsByNumeroFrota(maquina.getNumeroFrota())) {
            throw new Exception("Erro: A frota " + maquina.getNumeroFrota() + " já está cadastrada no sistema!");
        }
        return maquinaRepository.save(maquina);
    }

    // --- BUSCAS ---
    public List<Maquina> listarTodas() {
        return maquinaRepository.findAll();
    }

    public Optional<Maquina> buscarPorFrota(String frota) {
        return maquinaRepository.findByNumeroFrota(frota);
    }

    // --- DRAG AND DROP (VISUAL) ---
    public void atualizarFrenteTrabalho(String numeroFrota, String novaFrente) {
        Optional<Maquina> maquinaOpt = maquinaRepository.findByNumeroFrota(numeroFrota);
        if (maquinaOpt.isPresent()) {
            Maquina maquina = maquinaOpt.get();
            maquina.setFrenteTrabalho(novaFrente);
            maquinaRepository.save(maquina);
        }
    }

    public void atualizarCorDaMaquina(String numeroFrota, String novaCor) {
        Optional<Maquina> maquinaOpt = maquinaRepository.findByNumeroFrota(numeroFrota);
        if (maquinaOpt.isPresent()) {
            Maquina m = maquinaOpt.get();
            m.setStatusCor(novaCor);
            maquinaRepository.save(m);
        }
    }

    // --- MIGRAÇÃO EM LOTE (GESTORES) ---
    public int migrarGestor(String gestorAntigo, String gestorNovo) {
        // Busca todas as máquinas do "Pedro"
        List<Maquina> maquinas = maquinaRepository.findByGestorResponsavel(gestorAntigo);

        // Atualiza para "Michel"
        for (Maquina m : maquinas) {
            m.setGestorResponsavel(gestorNovo);
        }

        // Salva todas de uma vez
        maquinaRepository.saveAll(maquinas);
        return maquinas.size(); // Retorna a quantidade afetada
    }

    // --- IMPORTAÇÃO DE EXCEL (CORRIGIDA) ---
    public String importarExcel(File arquivo) throws Exception {
        List<Maquina> novasMaquinas = new ArrayList<>();

        // MEMÓRIA TEMPORÁRIA: Guarda as frotas lidas NESTE arquivo para evitar duplicatas internas
        Set<String> frotasNoArquivo = new HashSet<>();
        int ignoradas = 0;

        try (FileInputStream fis = new FileInputStream(arquivo);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0); // Lê a primeira aba

            // Loop pelas linhas (começa na 1 para pular cabeçalho)
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                // Lê as células com segurança (seja texto ou número)
                String frota = getCellValue(row.getCell(0));
                String desc = getCellValue(row.getCell(1));
                String gestor = getCellValue(row.getCell(2));

                if (frota.isEmpty()) continue;

                // --- A TRAVA DE SEGURANÇA ---
                // Verifica se já existe no Banco OU se já apareceu neste arquivo
                if (maquinaRepository.existsByNumeroFrota(frota) || frotasNoArquivo.contains(frota)) {
                    ignoradas++;
                    continue; // Pula para a próxima linha sem dar erro
                }

                // Marca como processada
                frotasNoArquivo.add(frota);

                // Cria o objeto
                Maquina m = new Maquina();
                m.setNumeroFrota(frota);
                m.setDescricao(desc);
                m.setGestorResponsavel(gestor);
                m.setFrenteTrabalho("Sem Frente"); // Padrão inicial
                m.setStatusCor("#2ecc71"); // Verde
                m.setEquipamentoSafra(true); // Padrão Safra

                novasMaquinas.add(m);
            }
        }

        // Salva tudo de uma vez
        if (!novasMaquinas.isEmpty()) {
            maquinaRepository.saveAll(novasMaquinas);
        }

        return "Importação Concluída!\n✅ Cadastradas: " + novasMaquinas.size() + "\n⚠️ Ignoradas (Já existiam ou duplicadas): " + ignoradas;
    }

    // Método auxiliar para converter células do Excel em String sem dar erro
    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                // Remove decimais se for número inteiro (Ex: frota 64080.0 vira 64080)
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    double valor = cell.getNumericCellValue();
                    if (valor == (long) valor) {
                        return String.format("%d", (long) valor);
                    } else {
                        return String.valueOf(valor);
                    }
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            default:
                return "";
        }
    }
}