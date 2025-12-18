package com.uendel.pimssupport.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.uendel.pimssupport.model.HistoricoOS;
import com.uendel.pimssupport.model.OrdemServico;
import com.uendel.pimssupport.model.TipoAtendimento;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class PdfService {

    // --- FONTES PADRONIZADAS (OpenPDF) ---
    private static final Font FONTE_TITULO_GIGANTE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.BLACK);
    private static final Font FONTE_TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, Color.BLACK);
    private static final Font FONTE_SUBTITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.DARK_GRAY);
    private static final Font FONTE_CABECALHO_TABELA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
    private static final Font FONTE_NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
    private static final Font FONTE_NEGRITO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
    private static final Font FONTE_PEQUENA = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);
    private static final Font FONTE_PEQUENA_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.BLACK);

    // =================================================================================
    // 1. RELATÓRIO INDIVIDUAL (FICHA DA OS) - CORRIGIDO
    // =================================================================================
    public void gerarPdfOrdemServico(OrdemServico os, File arquivoDestino) throws Exception {
        Document document = new Document(PageSize.A4, 30, 30, 30, 30);
        PdfWriter.getInstance(document, new FileOutputStream(arquivoDestino));

        document.open();

        // 1.1 Cabeçalho
        adicionarCabecalhoIndividual(document, os);

        // 1.2 Tabela de Dados Principais
        adicionarDadosGerais(document, os);

        // 1.3 Descrição do Problema
        adicionarDescricao(document, os);

        // 1.4 Histórico
        adicionarHistorico(document, os);

        // 1.5 Assinaturas
        adicionarAreaAssinatura(document);

        document.close();
    }

    private void adicionarCabecalhoIndividual(Document doc, OrdemServico os) throws DocumentException {
        Paragraph pEmpresa = new Paragraph("PIMS SUPPORT - GESTÃO DE MANUTENÇÃO", FONTE_SUBTITULO);
        pEmpresa.setAlignment(Element.ALIGN_CENTER);
        doc.add(pEmpresa);

        Paragraph pTitulo = new Paragraph("ORDEM DE SERVIÇO Nº " + os.getNumeroOS(), FONTE_TITULO_GIGANTE);
        pTitulo.setAlignment(Element.ALIGN_CENTER);
        pTitulo.setSpacingAfter(20);
        doc.add(pTitulo);
    }

    private void adicionarDadosGerais(Document doc, OrdemServico os) throws DocumentException {
        PdfPTable table = new PdfPTable(4); // 4 Colunas
        table.setWidthPercentage(100);
        table.setSpacingAfter(10);
        // Ajusta largura relativa: Rótulo, Valor, Rótulo, Valor
        table.setWidths(new float[]{3f, 5f, 3f, 5f});

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        String dataAbertura = os.getDataAbertura() != null ? os.getDataAbertura().format(fmt) : "-";
        String dataFechamento = os.getDataFechamento() != null ? os.getDataFechamento().format(fmt) : "EM ABERTO";

        // Linha 1
        addCellLabel(table, "Status:");
        addCellValue(table, os.getStatus().name());
        addCellLabel(table, "Prioridade:");
        addCellValue(table, os.getPrioridade() != null ? os.getPrioridade().name() : "-");

        // Linha 2
        addCellLabel(table, "Frota:");
        addCellValue(table, os.getMaquina().getNumeroFrota());
        addCellLabel(table, "Modelo:");
        addCellValue(table, os.getMaquina().getDescricao());

        // Linha 3
        addCellLabel(table, "Local:");
        addCellValue(table, os.getLocal().getDescricao());
        addCellLabel(table, "Frente:");
        addCellValue(table, os.getFrenteTrabalho().getNome());

        // Linha 4
        addCellLabel(table, "Solicitante:");
        addCellValue(table, os.getSolicitante() != null ? os.getSolicitante() : "-");
        addCellLabel(table, "Mecânico:");
        addCellValue(table, os.getMecanicoResponsavel() != null ? os.getMecanicoResponsavel().getNome() : "NÃO ATRIBUÍDO");

        // Linha 5
        addCellLabel(table, "Abertura:");
        addCellValue(table, dataAbertura);
        addCellLabel(table, "Fechamento:");
        addCellValue(table, dataFechamento);

        doc.add(table);
    }

    private void adicionarDescricao(Document doc, OrdemServico os) throws DocumentException {
        Paragraph pTitulo = new Paragraph("DESCRIÇÃO DO PROBLEMA / SERVIÇO", FONTE_SUBTITULO);
        pTitulo.setSpacingBefore(10);
        pTitulo.setSpacingAfter(5);
        doc.add(pTitulo);

        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);

        PdfPCell cell = new PdfPCell(new Phrase(os.getDescricaoProblema(), FONTE_NORMAL));
        cell.setPadding(10);
        cell.setMinimumHeight(60); // Espaço mínimo para escrita
        table.addCell(cell);

        doc.add(table);
    }

    private void adicionarHistorico(Document doc, OrdemServico os) throws DocumentException {
        if (os.getHistorico() == null || os.getHistorico().isEmpty()) return;

        Paragraph pTitulo = new Paragraph("HISTÓRICO DE APONTAMENTOS", FONTE_SUBTITULO);
        pTitulo.setSpacingBefore(20);
        pTitulo.setSpacingAfter(5);
        doc.add(pTitulo);

        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{3f, 4f, 8f});

        addHeaderCell(table, "DATA/HORA");
        addHeaderCell(table, "EVENTO");
        addHeaderCell(table, "DETALHES");

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        for (HistoricoOS hist : os.getHistorico()) {
            addCell(table, hist.getDataEvento().format(fmt), FONTE_PEQUENA);
            addCell(table, hist.getTitulo(), FONTE_PEQUENA_BOLD);
            addCell(table, hist.getDetalhe(), FONTE_PEQUENA);
        }

        doc.add(table);
    }

    private void adicionarAreaAssinatura(Document doc) throws DocumentException {
        Paragraph pSpace = new Paragraph(" ");
        pSpace.setSpacingAfter(50);
        doc.add(pSpace);

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.getDefaultCell().setBorder(Rectangle.NO_BORDER);

        PdfPCell cell1 = new PdfPCell(new Paragraph("___________________________________\nAssinatura do Mecânico", FONTE_NORMAL));
        cell1.setBorder(Rectangle.NO_BORDER);
        cell1.setHorizontalAlignment(Element.ALIGN_CENTER);

        PdfPCell cell2 = new PdfPCell(new Paragraph("___________________________________\nAssinatura do Gestor/Solicitante", FONTE_NORMAL));
        cell2.setBorder(Rectangle.NO_BORDER);
        cell2.setHorizontalAlignment(Element.ALIGN_CENTER);

        table.addCell(cell1);
        table.addCell(cell2);

        doc.add(table);

        Paragraph pFooter = new Paragraph("Gerado pelo PIMS Support em: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")), FONTE_PEQUENA);
        pFooter.setAlignment(Element.ALIGN_RIGHT);
        pFooter.setSpacingBefore(20);
        doc.add(pFooter);
    }

    // =================================================================================
    // 2. RELATÓRIO DE PAINEL (LISTAGEM PAISAGEM) - MANTIDO E ADAPTADO
    // =================================================================================
    public void gerarRelatorioPainel(List<OrdemServico> lista, File arquivoDestino) throws Exception {
        Document document = new Document(PageSize.A4.rotate(), 10, 10, 20, 20);
        PdfWriter.getInstance(document, new FileOutputStream(arquivoDestino));

        document.open();

        Paragraph pTitulo = new Paragraph("RELATÓRIO DE ACOMPANHAMENTO - " +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), FONTE_TITULO);
        pTitulo.setAlignment(Element.ALIGN_CENTER);
        pTitulo.setSpacingAfter(10);
        document.add(pTitulo);

        // Layout Otimizado
        float[] larguraColunas = {1.2f, 1.8f, 2f, 1.8f, 3f, 3.5f, 2.5f, 2f, 2f, 8f};
        PdfPTable table = new PdfPTable(larguraColunas);
        table.setWidthPercentage(100);

        // Cabeçalhos
        String[] headers = {"Prio.", "Tempo", "OS", "Frota", "Modelo", "Local/Frente", "Tipo", "Status", "Cond.", "Descrição"};
        for (String h : headers) {
            addHeaderCell(table, h.toUpperCase());
        }

        for (OrdemServico os : lista) {
            Color corFundo = Color.WHITE;
            Color corTexto = Color.BLACK;

            if (os.getTipoAtendimento() != null && os.getTipoAtendimento().getCorHex() != null) {
                corFundo = hexToPdfColor(os.getTipoAtendimento().getCorHex());
                if (isColorDark(corFundo)) corTexto = Color.WHITE;
            }

            // Fontes dinâmicas baseadas na cor do fundo
            Font fNormal = FontFactory.getFont(FontFactory.HELVETICA, 7, Font.NORMAL, corTexto);
            Font fBold = FontFactory.getFont(FontFactory.HELVETICA, 7, Font.BOLD, corTexto);

            addCellColor(table, os.getPrioridade() != null ? os.getPrioridade().name().substring(0, 1) : "-", fBold, corFundo);
            addCellColor(table, calcularTempo(os), fNormal, corFundo);
            addCellColor(table, os.getNumeroOS(), fBold, corFundo);
            addCellColor(table, os.getMaquina() != null ? os.getMaquina().getNumeroFrota() : "-", fBold, corFundo);
            addCellColor(table, os.getMaquina() != null ? os.getMaquina().getDescricao() : "-", fNormal, corFundo);

            String local = (os.getLocal() != null ? os.getLocal().getDescricao() : "");
            if(os.getFrenteTrabalho() != null) local += "\n(" + os.getFrenteTrabalho().getNome() + ")";
            addCellColor(table, local, fNormal, corFundo);

            addCellColor(table, os.getTipoAtendimento() != null ? os.getTipoAtendimento().getDescricao() : "-", fBold, corFundo);
            addCellColor(table, os.getStatus() != null ? os.getStatus().name() : "-", fNormal, corFundo);
            addCellColor(table, os.getTipo() != null ? os.getTipo().toString() : "-", fNormal, corFundo);
            addCellColor(table, os.getDescricaoProblema(), fNormal, corFundo);
        }

        document.add(table);

        // Legenda
        document.add(new Paragraph(" "));
        List<TipoAtendimento> tiposEmUso = lista.stream()
                .map(OrdemServico::getTipoAtendimento)
                .filter(Objects::nonNull)
                .distinct()
                .sorted(Comparator.comparing(TipoAtendimento::getDescricao))
                .collect(Collectors.toList());

        if (!tiposEmUso.isEmpty()) {
            adicionarLegendaDinamica(document, tiposEmUso);
        }

        document.close();
    }

    private void adicionarLegendaDinamica(Document doc, List<TipoAtendimento> tipos) throws DocumentException {
        Paragraph p = new Paragraph("LEGENDA DE CORES:", new Font(Font.HELVETICA, 8, Font.BOLD));
        p.setSpacingAfter(5);
        doc.add(p);

        int colunas = Math.min(tipos.size(), 6);
        PdfPTable table = new PdfPTable(colunas);
        table.setWidthPercentage(100);
        table.setHorizontalAlignment(Element.ALIGN_LEFT);

        for (TipoAtendimento tipo : tipos) {
            Color bg = hexToPdfColor(tipo.getCorHex());
            Color fg = isColorDark(bg) ? Color.WHITE : Color.BLACK;

            PdfPCell cell = new PdfPCell(new Phrase(tipo.getDescricao(), FontFactory.getFont(FontFactory.HELVETICA, 7, Font.BOLD, fg)));
            cell.setBackgroundColor(bg);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(5);
            table.addCell(cell);
        }
        doc.add(table);
    }

    // --- MÉTODOS AUXILIARES ---

    private void addCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        cell.setPadding(4);
        table.addCell(cell);
    }

    // Auxiliar para dados chave-valor (Ficha)
    private void addCellLabel(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FONTE_NEGRITO));
        cell.setBackgroundColor(Color.LIGHT_GRAY);
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void addCellValue(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FONTE_NORMAL));
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void addHeaderCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FONTE_CABECALHO_TABELA));
        cell.setBackgroundColor(Color.DARK_GRAY);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(4);
        table.addCell(cell);
    }

    private void addCellColor(PdfPTable table, String text, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text.toUpperCase() : "", font));
        cell.setBackgroundColor(bg);
        cell.setPadding(3);
        table.addCell(cell);
    }

    private String calcularTempo(OrdemServico os) {
        if(os.getDataAbertura() == null) return "-";
        LocalDateTime fim = os.getDataFechamento() != null ? os.getDataFechamento() : LocalDateTime.now();
        long minutos = ChronoUnit.MINUTES.between(os.getDataAbertura(), fim);
        return (minutos / (24 * 60)) + "d " + ((minutos / 60) % 24) + "h";
    }

    private Color hexToPdfColor(String hex) {
        if (hex == null || !hex.startsWith("#") || hex.length() != 7) return Color.WHITE;
        try {
            return new Color(
                    Integer.valueOf(hex.substring(1, 3), 16),
                    Integer.valueOf(hex.substring(3, 5), 16),
                    Integer.valueOf(hex.substring(5, 7), 16)
            );
        } catch (Exception e) { return Color.WHITE; }
    }

    private boolean isColorDark(Color color) {
        double brightness = (color.getRed() * 299 + color.getGreen() * 587 + color.getBlue() * 114) / 1000;
        return brightness < 128;
    }
}