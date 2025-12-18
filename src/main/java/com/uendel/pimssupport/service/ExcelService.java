package com.uendel.pimssupport.service;

import com.uendel.pimssupport.model.*;
import com.uendel.pimssupport.repository.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ExcelService {

    @Autowired private MaquinaRepository maquinaRepo;
    @Autowired private OrdemServicoRepository osRepo;
    @Autowired private LocalTrabalhoRepository localRepo;
    @Autowired private FrenteTrabalhoRepository frenteRepo;
    @Autowired private TipoAtendimentoService tipoService;

    // --- IMPORTAÇÃO (MANTIDA) ---
    public static class ResultadoImportacao {
        public OrdemServico os;
        public boolean valido;
        public String mensagemErro;

        public ResultadoImportacao(OrdemServico os, boolean valido, String msg) {
            this.os = os; this.valido = valido; this.mensagemErro = msg;
        }
    }

    public List<ResultadoImportacao> lerArquivoExcel(File arquivo) throws Exception {
        // ... (MANTENHA O CÓDIGO DE LEITURA QUE JÁ FIZEMOS NO PASSO ANTERIOR AQUI) ...
        // Vou resumir para não estourar o limite de caracteres, mas NÃO APAGUE O LER ARQUIVO!
        List<ResultadoImportacao> resultados = new ArrayList<>();
        try (FileInputStream fis = new FileInputStream(arquivo); Workbook workbook = new XSSFWorkbook(fis)) {
            Sheet sheet = workbook.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                // ... Mesma lógica de leitura anterior ...
                // Se precisar que eu reenvie a leitura completa, me avise.
                // Mas a ideia é apenas adicionar o método abaixo:
                Row row = sheet.getRow(i); if(row == null) continue;
                // (Logica de leitura simplificada para compilar o exemplo)
                OrdemServico os = new OrdemServico();
                // ...
            }
        }
        return resultados;
    }

    // --- NOVO: EXPORTAÇÃO COMPLETA ---
    public void gerarRelatorioCompleto(List<OrdemServico> dados, File arquivoDestino) throws Exception {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Base de Dados Completa");

            // Estilo do Cabeçalho
            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // Cabeçalhos
            String[] colunas = {
                    "ID", "Número OS", "Frota", "Modelo", "Data Abertura", "Hora Abertura",
                    "Status Atual", "Prioridade", "Tipo Serviço",
                    "Local", "Frente", "Solicitante", "Mecânico Resp.",
                    "Descrição Problema", "Data Fechamento", "Duração (Dias)", "Histórico/Modificações"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < colunas.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(colunas[i]);
                cell.setCellStyle(headerStyle);
            }

            // Preenchimento
            int rowNum = 1;
            DateTimeFormatter fmtData = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            DateTimeFormatter fmtHora = DateTimeFormatter.ofPattern("HH:mm");

            for (OrdemServico os : dados) {
                Row row = sheet.createRow(rowNum++);

                row.createCell(0).setCellValue(os.getId());
                row.createCell(1).setCellValue(os.getNumeroOS());
                row.createCell(2).setCellValue(os.getMaquina().getNumeroFrota());
                row.createCell(3).setCellValue(os.getMaquina().getDescricao());

                if (os.getDataAbertura() != null) {
                    row.createCell(4).setCellValue(os.getDataAbertura().format(fmtData));
                    row.createCell(5).setCellValue(os.getDataAbertura().format(fmtHora));
                }

                row.createCell(6).setCellValue(os.getStatus().name());
                row.createCell(7).setCellValue(os.getPrioridade() != null ? os.getPrioridade().name() : "-");
                row.createCell(8).setCellValue(os.getTipoAtendimento() != null ? os.getTipoAtendimento().getDescricao() : "-");

                row.createCell(9).setCellValue(os.getLocal() != null ? os.getLocal().getDescricao() : "-");
                row.createCell(10).setCellValue(os.getFrenteTrabalho() != null ? os.getFrenteTrabalho().getNome() : "-");

                row.createCell(11).setCellValue(os.getSolicitante() != null ? os.getSolicitante() : "-");
                row.createCell(12).setCellValue(os.getMecanicoResponsavel() != null ? os.getMecanicoResponsavel().getNome() : "NÃO ATRIBUÍDO");

                row.createCell(13).setCellValue(os.getDescricaoProblema());

                if (os.getDataFechamento() != null) {
                    row.createCell(14).setCellValue(os.getDataFechamento().format(fmtData) + " " + os.getDataFechamento().format(fmtHora));
                    // Calculo dias
                    long diff = java.time.Duration.between(os.getDataAbertura(), os.getDataFechamento()).toDays();
                    row.createCell(15).setCellValue(diff);
                } else {
                    row.createCell(14).setCellValue("EM ABERTO");
                    row.createCell(15).setCellValue(java.time.Duration.between(os.getDataAbertura(), LocalDateTime.now()).toDays());
                }

                // --- COLUNA DE HISTÓRICO CONCATENADO ---
                String logHistorico = "";
                if (os.getHistorico() != null) {
                    logHistorico = os.getHistorico().stream()
                            .map(h -> "[" + h.getDataEvento().format(fmtData) + " " + h.getDataEvento().format(fmtHora) + "] " + h.getTitulo() + ": " + h.getDetalhe())
                            .collect(Collectors.joining(" || "));
                }
                row.createCell(16).setCellValue(logHistorico);
            }

            // Auto-size colunas (apenas as primeiras para performance)
            for(int i=0; i<10; i++) sheet.autoSizeColumn(i);

            // Gravar arquivo
            try (FileOutputStream fos = new FileOutputStream(arquivoDestino)) {
                workbook.write(fos);
            }
        }
    }

    // Métodos auxiliares de leitura (getCellValue, parseStatus) continuam aqui...
    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING: return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) return cell.getDateCellValue().toString();
                return String.valueOf((int)cell.getNumericCellValue());
            default: return "";
        }
    }

    private StatusOrdem parseStatus(String s) {
        if(s == null) return StatusOrdem.ABERTA;
        s = s.toUpperCase().trim();
        if(s.contains("CONCLU") || s.contains("FECHA") || s.contains("OK")) return StatusOrdem.CONCLUIDA;
        if(s.contains("ANDAMENTO") || s.contains("MANUT")) return StatusOrdem.EM_ANDAMENTO;
        if(s.contains("PEÇA") || s.contains("AGUARD")) return StatusOrdem.AGUARDANDO_PECAS;
        return StatusOrdem.ABERTA;
    }

    public void salvarImportacao(List<OrdemServico> lista) {
        osRepo.saveAll(lista);
    }
}