package com.uendel.pimssupport.service;

import com.uendel.pimssupport.model.LocalTrabalho;
import com.uendel.pimssupport.repository.LocalTrabalhoRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class LocalTrabalhoService {

    @Autowired
    private LocalTrabalhoRepository repository;

    public List<LocalTrabalho> listarTodos() {
        return repository.findAll();
    }

    public LocalTrabalho salvar(LocalTrabalho local) throws Exception {
        // Se for novo e o código já existe, erro
        if (local.getId() == null && repository.existsByCodigo(local.getCodigo())) {
            throw new Exception("Já existe um local com o código " + local.getCodigo());
        }
        return repository.save(local);
    }

    public void deletar(Long id) {
        repository.deleteById(id);
    }

    // --- IMPORTAÇÃO DE EXCEL CORRIGIDA (BLINDADA) ---
    public String importarExcel(File arquivo) throws Exception {
        List<LocalTrabalho> novos = new ArrayList<>();

        // Memória para evitar duplicatas DENTRO do arquivo
        Set<String> codigosNoArquivo = new HashSet<>();
        int ignorados = 0;

        try (FileInputStream fis = new FileInputStream(arquivo);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);

            // Começa da linha 1 (pula cabeçalho)
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String codigo = getCellValue(row.getCell(0)); // Coluna A
                String desc = getCellValue(row.getCell(1));   // Coluna B

                if (codigo.isEmpty()) continue;

                // TRAVA DE SEGURANÇA:
                // 1. Já existe no banco? OU
                // 2. Já apareceu neste arquivo antes?
                if (repository.existsByCodigo(codigo) || codigosNoArquivo.contains(codigo)) {
                    ignorados++;
                    continue; // Pula
                }

                // Marca como processado
                codigosNoArquivo.add(codigo);

                LocalTrabalho l = new LocalTrabalho(null, codigo, desc);
                novos.add(l);
            }
        }

        if (!novos.isEmpty()) {
            repository.saveAll(novos);
        }

        return "Importados: " + novos.size() + "\nIgnorados (Duplicados): " + ignorados;
    }

    // Método auxiliar melhorado para ler números sem ".0" no final
    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                // Remove decimais se for número inteiro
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
            default:
                return "";
        }
    }
}