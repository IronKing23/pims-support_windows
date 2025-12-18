package com.uendel.pimssupport.service;

import com.uendel.pimssupport.model.TipoAtendimento;
import com.uendel.pimssupport.repository.TipoAtendimentoRepository;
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
public class TipoAtendimentoService {

    @Autowired
    private TipoAtendimentoRepository repository;

    public List<TipoAtendimento> listarTodos() {
        return repository.findAll();
    }

    public TipoAtendimento salvar(TipoAtendimento tipo) throws Exception {
        if (tipo.getId() == null && repository.existsByCodigo(tipo.getCodigo())) {
            throw new Exception("O código " + tipo.getCodigo() + " já está em uso!");
        }
        return repository.save(tipo);
    }

    public void deletar(Long id) {
        repository.deleteById(id);
    }

    // --- IMPORTAÇÃO DE EXCEL ---
    public String importarExcel(File arquivo) throws Exception {
        List<TipoAtendimento> novos = new ArrayList<>();
        Set<String> codigosNoArquivo = new HashSet<>();
        int ignorados = 0;

        try (FileInputStream fis = new FileInputStream(arquivo);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String codigo = getCellValue(row.getCell(0));
                String desc = getCellValue(row.getCell(1));

                if (codigo.isEmpty()) continue;

                // Proteção contra duplicatas
                if (repository.existsByCodigo(codigo) || codigosNoArquivo.contains(codigo)) {
                    ignorados++;
                    continue;
                }

                codigosNoArquivo.add(codigo);

                // Cria com cor padrão (Cinza), depois o usuário altera
                novos.add(new TipoAtendimento(null, codigo, desc, "#57606f"));
            }
        }

        if (!novos.isEmpty()) repository.saveAll(novos);
        return "Importados: " + novos.size() + "\nIgnorados (Duplicados): " + ignorados;
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        if (cell.getCellType() == CellType.NUMERIC) {
            return String.valueOf((int) cell.getNumericCellValue());
        }
        return cell.getStringCellValue();
    }
}