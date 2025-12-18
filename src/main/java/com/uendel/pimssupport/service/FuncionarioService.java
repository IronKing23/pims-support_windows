package com.uendel.pimssupport.service;

import com.uendel.pimssupport.model.Funcionario;
import com.uendel.pimssupport.repository.FuncionarioRepository;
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
public class FuncionarioService {

    @Autowired
    private FuncionarioRepository repository;

    public List<Funcionario> listarTodos() {
        return repository.findAll();
    }

    public Funcionario salvar(Funcionario f) throws Exception {
        // Validação de Duplicidade na Criação
        if (f.getId() == null && repository.existsByMatricula(f.getMatricula())) {
            throw new Exception("Matrícula " + f.getMatricula() + " já cadastrada!");
        }
        return repository.save(f);
    }

    public void deletar(Long id) {
        repository.deleteById(id);
    }

    // --- IMPORTAÇÃO DE EXCEL ---
    public String importarExcel(File arquivo) throws Exception {
        List<Funcionario> novos = new ArrayList<>();
        Set<String> matriculasNoArquivo = new HashSet<>();
        int ignorados = 0;

        try (FileInputStream fis = new FileInputStream(arquivo);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String mat = getCellValue(row.getCell(0));
                String nome = getCellValue(row.getCell(1));
                String cargo = getCellValue(row.getCell(2));

                if (mat.isEmpty()) continue;

                // Bloqueia duplicatas (Banco ou Arquivo)
                if (repository.existsByMatricula(mat) || matriculasNoArquivo.contains(mat)) {
                    ignorados++;
                    continue;
                }

                matriculasNoArquivo.add(mat);
                novos.add(new Funcionario(null, mat, nome, cargo));
            }
        }

        if (!novos.isEmpty()) repository.saveAll(novos);

        return "Importados: " + novos.size() + "\nIgnorados (Já existiam): " + ignorados;
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        if (cell.getCellType() == CellType.NUMERIC) {
            return String.valueOf((int) cell.getNumericCellValue());
        }
        return cell.getStringCellValue();
    }
}