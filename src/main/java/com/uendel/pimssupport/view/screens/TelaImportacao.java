package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.OrdemServico;
import com.uendel.pimssupport.service.ExcelService;
import com.uendel.pimssupport.service.OrdemServicoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Component
public class TelaImportacao {

    @Autowired private ExcelService excelService;
    @Autowired private OrdemServicoService osService; // Necessário para buscar dados para exportar

    private Consumer<Void> onVoltar;

    // UI Components Importação
    private TableView<ExcelService.ResultadoImportacao> tabelaPreview;
    private Label lblStatusImp;
    private Button btnImportar;

    public void setNavegacao(Consumer<Void> onVoltar) {
        this.onVoltar = onVoltar;
    }

    public VBox render() {
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.getStyleClass().add("painel-fundo");

        // --- HEADER COM BOTÃO VOLTAR ---
        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);
        Button btnBack = new Button("⬅ Voltar");
        btnBack.getStyleClass().add("button");
        btnBack.setOnAction(e -> { if(onVoltar != null) onVoltar.accept(null); });

        Label titleMain = new Label("Central de Dados (Excel)");
        titleMain.getStyleClass().add("titulo-grande");

        header.getChildren().addAll(btnBack, titleMain);
        layout.getChildren().add(header);

        // --- SISTEMA DE ABAS ---
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        // Estilo das abas
        tabPane.setStyle("-fx-background-color: transparent;");

        // ABA 1: IMPORTAR
        Tab tabImport = new Tab("📥 Importar Legado");
        tabImport.setContent(criarConteudoImportacao());

        // ABA 2: EXPORTAR (NOVO)
        Tab tabExport = new Tab("📤 Exportar Dados");
        tabExport.setContent(criarConteudoExportacao());

        tabPane.getTabs().addAll(tabImport, tabExport);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        layout.getChildren().add(tabPane);
        return layout;
    }

    // =================================================================================
    // LÓGICA DE IMPORTAÇÃO (MANTIDA DO PASSO ANTERIOR)
    // =================================================================================
    private VBox criarConteudoImportacao() {
        VBox box = new VBox(15);
        box.setPadding(new Insets(20));
        box.setStyle("-fx-background-color: -color-bg-card; -fx-background-radius: 5;");

        // Tutorial
        VBox tutorial = criarCardInstrucoes();

        // Ações
        HBox actions = new HBox(15);
        actions.setAlignment(Pos.CENTER_LEFT);
        Button btnLoad = new Button("📂 Carregar Arquivo Excel");
        btnLoad.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-weight: bold;");
        btnLoad.setOnAction(e -> selecionarArquivoImportacao());

        lblStatusImp = new Label("Aguardando arquivo...");

        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        btnImportar = new Button("✅ Confirmar e Salvar no Banco");
        btnImportar.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold;");
        btnImportar.setDisable(true);
        btnImportar.setOnAction(e -> finalizarImportacao());

        actions.getChildren().addAll(btnLoad, lblStatusImp, spacer, btnImportar);

        // Tabela
        tabelaPreview = new TableView<>();
        tabelaPreview.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(tabelaPreview, Priority.ALWAYS);

        configurarColunasTabela(); // (Método extraído abaixo)

        box.getChildren().addAll(tutorial, actions, tabelaPreview);
        return box;
    }

    // =================================================================================
    // LÓGICA DE EXPORTAÇÃO (NOVA)
    // =================================================================================
    private VBox criarConteudoExportacao() {
        VBox box = new VBox(20);
        box.setPadding(new Insets(40));
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-background-color: -color-bg-card; -fx-background-radius: 5;");

        Label lblTitulo = new Label("Exportação Completa da Base de Dados");
        lblTitulo.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: -color-fg-primary;");

        Label lblDesc = new Label("Esta operação irá gerar um arquivo Excel (.xlsx) contendo TODAS as Ordens de Serviço,\n" +
                "incluindo status, datas, tempos de atendimento e o histórico completo de modificações.\n" +
                "Ideal para backup, auditoria ou criação de Dashboards externos (Power BI).");
        lblDesc.setStyle("-fx-font-size: 14px; -fx-text-fill: -color-fg-secondary; -fx-text-alignment: CENTER;");

        Button btnExportar = new Button("📥 BAIXAR DADOS COMPLETOS (EXCEL)");
        btnExportar.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 15 30 15 30; -fx-cursor: hand;");

        btnExportar.setOnAction(e -> acaoExportarDados());

        box.getChildren().addAll(lblTitulo, lblDesc, new Separator(), btnExportar);
        return box;
    }

    private void acaoExportarDados() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Salvar Relatório Completo");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files", "*.xlsx"));
        fc.setInitialFileName("Base_Completa_PIMS_" + java.time.LocalDate.now() + ".xlsx");

        File file = fc.showSaveDialog(null);
        if (file != null) {
            try {
                // Busca TUDO do banco
                List<OrdemServico> todosDados = osService.listarTodas();

                // Chama o serviço para gerar o Excel
                excelService.gerarRelatorioCompleto(todosDados, file);

                Alert a = new Alert(Alert.AlertType.INFORMATION);
                a.setTitle("Sucesso");
                a.setHeaderText("Exportação Concluída");
                a.setContentText("Arquivo salvo com sucesso em:\n" + file.getAbsolutePath());
                a.showAndWait();

            } catch (Exception ex) {
                Alert a = new Alert(Alert.AlertType.ERROR);
                a.setTitle("Erro");
                a.setHeaderText("Falha na Exportação");
                a.setContentText(ex.getMessage());
                a.showAndWait();
                ex.printStackTrace();
            }
        }
    }

    // --- MÉTODOS AUXILIARES E DE UI (Igual ao anterior) ---

    private void selecionarArquivoImportacao() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Selecione a Planilha de Importação");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files", "*.xlsx", "*.xls"));
        File file = fc.showOpenDialog(null);

        if (file != null) {
            try {
                lblStatusImp.setText("Lendo arquivo...");
                List<ExcelService.ResultadoImportacao> resultado = excelService.lerArquivoExcel(file);
                tabelaPreview.setItems(FXCollections.observableArrayList(resultado));
                long validos = resultado.stream().filter(r -> r.valido).count();
                lblStatusImp.setText("Registros: " + resultado.size() + " | Válidos: " + validos);
                btnImportar.setDisable(validos == 0);
            } catch (Exception ex) {
                Alert a = new Alert(Alert.AlertType.ERROR);
                a.setContentText("Erro ao ler: " + ex.getMessage());
                a.showAndWait();
            }
        }
    }

    private void finalizarImportacao() {
        List<OrdemServico> paraSalvar = tabelaPreview.getItems().stream()
                .filter(r -> r.valido).map(r -> r.os).collect(Collectors.toList());
        if(paraSalvar.isEmpty()) return;
        try {
            excelService.salvarImportacao(paraSalvar);
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("Sucesso");
            a.setContentText(paraSalvar.size() + " registros importados!");
            a.showAndWait();
            tabelaPreview.getItems().clear();
            btnImportar.setDisable(true);
            lblStatusImp.setText("Importação concluída.");
        } catch (Exception ex) {
            Alert a = new Alert(Alert.AlertType.ERROR);
            a.setContentText("Erro ao salvar: " + ex.getMessage());
            a.showAndWait();
        }
    }

    private VBox criarCardInstrucoes() {
        VBox card = new VBox(5);
        card.getStyleClass().add("card");
        card.setStyle("-fx-background-color: -color-bg-subtle; -fx-padding: 10; -fx-border-color: -color-accent; -fx-border-width: 0 0 0 3;");
        Label l = new Label("📋 Layout: Col A: OS | Col B: Data | Col C: Frota | Col D: Descrição | Col E: Status");
        l.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-fg-secondary;");
        card.getChildren().add(l);
        return card;
    }

    private void configurarColunasTabela() {
        TableColumn<ExcelService.ResultadoImportacao, String> colSt = new TableColumn<>("Valid");
        colSt.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().valido ? "OK" : "ERRO"));
        colSt.setCellFactory(c -> new TableCell<>(){
            @Override protected void updateItem(String item, boolean e) {
                super.updateItem(item, e);
                if(e || item==null){setText(null);setStyle("");}
                else{setText(item); setStyle(item.equals("OK") ? "-fx-text-fill:green; -fx-font-weight:bold;" : "-fx-text-fill:red; -fx-font-weight:bold;");}
            }
        });

        TableColumn<ExcelService.ResultadoImportacao, String> colMsg = new TableColumn<>("Erro");
        colMsg.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().mensagemErro));

        TableColumn<ExcelService.ResultadoImportacao, String> colOS = new TableColumn<>("OS");
        colOS.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().os.getNumeroOS()));

        TableColumn<ExcelService.ResultadoImportacao, String> colFrota = new TableColumn<>("Frota");
        colFrota.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().os.getMaquina().getNumeroFrota()));

        tabelaPreview.getColumns().addAll(colSt, colMsg, colOS, colFrota);
    }
}