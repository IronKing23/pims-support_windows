package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.FrenteTrabalho;
import com.uendel.pimssupport.model.LocalTrabalho;
import com.uendel.pimssupport.service.FrenteTrabalhoService;
import com.uendel.pimssupport.service.LocalTrabalhoService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;

@Component
public class TelaConfiguracao {

    @Autowired
    private FrenteTrabalhoService frenteService;
    @Autowired
    private LocalTrabalhoService localService;

    // Estados para edição
    private Long idFrenteEdit = null;
    private Long idLocalEdit = null;

    // Listas observáveis
    private ObservableList<LocalTrabalho> masterLocais = FXCollections.observableArrayList();

    public VBox render() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(20));
        layout.getStyleClass().add("painel-fundo"); // Fundo do tema

        // --- 1. CABEÇALHO ---
        HBox header = new HBox();
        header.setPadding(new Insets(20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("card");

        Label titulo = new Label("Configurações do Sistema");
        titulo.getStyleClass().add("titulo-grande");

        Label subTitulo = new Label("Gerencie áreas, locais, safras e frentes de trabalho.");
        subTitulo.getStyleClass().add("texto-comum");
        subTitulo.setStyle("-fx-opacity: 0.6; -fx-font-size: 12px;");

        VBox titulos = new VBox(2, titulo, subTitulo);
        header.getChildren().add(titulos);

        // --- 2. SISTEMA DE ABAS ---
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-background-color: transparent;");

        Tab tabFrentes = new Tab("🚜 Frentes e Safras", criarAbaFrentes());
        Tab tabLocais = new Tab("📍 Locais e Fazendas", criarAbaLocais());

        tabPane.getTabs().addAll(tabFrentes, tabLocais);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        layout.getChildren().addAll(header, tabPane);
        return layout;
    }

    // =================================================================================
    // ABA 1: FRENTES DE TRABALHO
    // =================================================================================
    private HBox criarAbaFrentes() {
        HBox container = new HBox(20);
        container.setPadding(new Insets(10));
        container.setAlignment(Pos.TOP_LEFT);

        // --- ESQUERDA: FORMULÁRIO ---
        VBox formPanel = new VBox(15);
        formPanel.setPadding(new Insets(20));
        formPanel.getStyleClass().add("card");
        formPanel.setPrefWidth(350);

        Label lblForm = new Label("Nova Frente / Safra");
        lblForm.getStyleClass().add("texto-destaque");

        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(15);

        TextField txtNome = new TextField();
        txtNome.setPromptText("Ex: Safra 2025");

        TextField txtGestor = new TextField();
        txtGestor.setPromptText("Nome do Gestor");

        ColorPicker colorPicker = new ColorPicker(Color.BLUE);
        colorPicker.setMaxWidth(Double.MAX_VALUE);
        colorPicker.setStyle("-fx-color-label-visible: true;");

        form.add(criarLabelCampo("Nome:"), 0, 0); form.add(txtNome, 1, 0);
        form.add(criarLabelCampo("Gestor:"), 0, 1); form.add(txtGestor, 1, 1);
        form.add(criarLabelCampo("Cor Visual:"), 0, 2); form.add(colorPicker, 1, 2);

        // Botões
        HBox boxBtn = new HBox(10);
        boxBtn.setAlignment(Pos.CENTER_RIGHT);

        Button btnNovo = new Button("Limpar");
        configurarBotaoAnimado(btnNovo, "#95a5a6"); // Cinza

        Button btnSalvar = new Button("Salvar");
        configurarBotaoAnimado(btnSalvar, "#27ae60"); // Verde

        boxBtn.getChildren().addAll(btnNovo, btnSalvar);

        Button btnExcluir = new Button("🗑 Excluir Selecionado");
        configurarBotaoAnimado(btnExcluir, "#c0392b"); // Vermelho
        btnExcluir.setMaxWidth(Double.MAX_VALUE);
        btnExcluir.setDisable(true);

        formPanel.getChildren().addAll(lblForm, new Separator(), form, boxBtn, new Separator(), btnExcluir);

        // --- DIREITA: LISTA ---
        VBox listPanel = new VBox(10);
        listPanel.setPadding(new Insets(20));
        listPanel.getStyleClass().add("card");
        HBox.setHgrow(listPanel, Priority.ALWAYS);

        Label lblLista = new Label("Frentes Cadastradas");
        lblLista.getStyleClass().add("texto-destaque");

        ListView<FrenteTrabalho> lista = new ListView<>();
        lista.getItems().addAll(frenteService.listarTodas());
        VBox.setVgrow(lista, Priority.ALWAYS);

        // Custom Cell Factory
        lista.setCellFactory(param -> new ListCell<>() {
            @Override protected void updateItem(FrenteTrabalho item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null); setGraphic(null); setStyle("");
                } else {
                    HBox cellLayout = new HBox(10);
                    cellLayout.setAlignment(Pos.CENTER_LEFT);

                    // Bolinha de cor
                    Pane colorCircle = new Pane();
                    colorCircle.setPrefSize(12, 12);
                    colorCircle.setStyle("-fx-background-color: " + item.getCorHex() + "; -fx-background-radius: 50%;");

                    VBox textInfo = new VBox(2);
                    Label lNome = new Label(item.getNome());
                    lNome.setStyle("-fx-font-weight: bold;");
                    Label lGestor = new Label("Gestor: " + item.getNomeGestor());
                    lGestor.setStyle("-fx-font-size: 10px; -fx-opacity: 0.7;");
                    textInfo.getChildren().addAll(lNome, lGestor);

                    cellLayout.getChildren().addAll(colorCircle, textInfo);
                    setGraphic(cellLayout);
                }
            }
        });

        // Eventos
        lista.getSelectionModel().selectedItemProperty().addListener((o, old, novo) -> {
            if (novo != null) {
                idFrenteEdit = novo.getId();
                txtNome.setText(novo.getNome());
                txtGestor.setText(novo.getNomeGestor());
                try { colorPicker.setValue(Color.web(novo.getCorHex())); } catch (Exception e) {}
                btnSalvar.setText("Atualizar");
                configurarBotaoAnimado(btnSalvar, "#2980b9"); // Azul
                btnExcluir.setDisable(false);
            }
        });

        btnNovo.setOnAction(e -> {
            idFrenteEdit = null; txtNome.clear(); txtGestor.clear();
            btnSalvar.setText("Salvar");
            configurarBotaoAnimado(btnSalvar, "#27ae60");
            btnExcluir.setDisable(true);
            lista.getSelectionModel().clearSelection();
        });

        btnSalvar.setOnAction(e -> {
            try {
                String hex = String.format("#%02X%02X%02X", (int)(colorPicker.getValue().getRed()*255), (int)(colorPicker.getValue().getGreen()*255), (int)(colorPicker.getValue().getBlue()*255));
                FrenteTrabalho f = new FrenteTrabalho(idFrenteEdit, txtNome.getText(), hex, txtGestor.getText());
                frenteService.salvar(f);
                btnNovo.fire();
                lista.getItems().setAll(frenteService.listarTodas());
                mostrarAlerta("Sucesso", "Dados salvos.");
            } catch (Exception ex) { mostrarAlerta("Erro", ex.getMessage()); }
        });

        btnExcluir.setOnAction(e -> {
            FrenteTrabalho sel = lista.getSelectionModel().getSelectedItem();
            if (sel != null) {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Excluir frente '" + sel.getNome() + "'?", ButtonType.YES, ButtonType.NO);
                confirm.showAndWait().ifPresent(resp -> {
                    if (resp == ButtonType.YES) {
                        try {
                            frenteService.deletar(sel.getId());
                            btnNovo.fire();
                            lista.getItems().setAll(frenteService.listarTodas());
                            mostrarAlerta("Sucesso", "Frente removida.");
                        } catch (Exception ex) { mostrarAlerta("Erro", ex.getMessage()); }
                    }
                });
            }
        });

        listPanel.getChildren().addAll(lblLista, lista);
        container.getChildren().addAll(formPanel, listPanel);
        return container;
    }

    // =================================================================================
    // ABA 2: LOCAIS E FAZENDAS
    // =================================================================================
    private HBox criarAbaLocais() {
        HBox container = new HBox(20);
        container.setPadding(new Insets(10));
        container.setAlignment(Pos.TOP_LEFT);

        // --- ESQUERDA: FORMULÁRIO ---
        VBox formPanel = new VBox(15);
        formPanel.setPadding(new Insets(20));
        formPanel.getStyleClass().add("card");
        formPanel.setPrefWidth(350);

        Label lblForm = new Label("Cadastro de Local");
        lblForm.getStyleClass().add("texto-destaque");

        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(15);

        TextField txtCodigo = new TextField();
        txtCodigo.setPromptText("Cód (Ex: 1020)");

        TextField txtDesc = new TextField();
        txtDesc.setPromptText("Nome da Fazenda/Local");

        form.add(criarLabelCampo("Código:"), 0, 0); form.add(txtCodigo, 1, 0);
        form.add(criarLabelCampo("Descrição:"), 0, 1); form.add(txtDesc, 1, 1);

        // Botões
        HBox boxBtn = new HBox(10);
        boxBtn.setAlignment(Pos.CENTER_RIGHT);

        Button btnNovo = new Button("Limpar");
        configurarBotaoAnimado(btnNovo, "#95a5a6");

        Button btnSalvar = new Button("Salvar");
        configurarBotaoAnimado(btnSalvar, "#27ae60");

        boxBtn.getChildren().addAll(btnNovo, btnSalvar);

        Button btnExcluir = new Button("🗑 Excluir Selecionado");
        configurarBotaoAnimado(btnExcluir, "#c0392b");
        btnExcluir.setMaxWidth(Double.MAX_VALUE);
        btnExcluir.setDisable(true);

        // Importação Excel
        VBox boxExcel = new VBox(10);
        boxExcel.setPadding(new Insets(10));
        boxExcel.setStyle("-fx-background-color: -color-bg-app; -fx-background-radius: 5;");

        Label lblInstrucao = new Label("Importação em Lote (.xlsx)");
        lblInstrucao.setStyle("-fx-font-weight: bold; -fx-font-size: 11px;");

        Button btnExcel = new Button("📥 Importar Excel");
        configurarBotaoAnimado(btnExcel, "#8e44ad"); // Roxo
        btnExcel.setMaxWidth(Double.MAX_VALUE);

        boxExcel.getChildren().addAll(lblInstrucao, btnExcel);

        formPanel.getChildren().addAll(lblForm, new Separator(), form, boxBtn, new Separator(), btnExcluir, new Separator(), boxExcel);

        // --- DIREITA: LISTA E PESQUISA ---
        VBox listPanel = new VBox(10);
        listPanel.setPadding(new Insets(20));
        listPanel.getStyleClass().add("card");
        HBox.setHgrow(listPanel, Priority.ALWAYS);

        // Barra de Pesquisa
        HBox searchBar = new HBox(10);
        searchBar.setAlignment(Pos.CENTER_LEFT);
        TextField txtPesquisa = new TextField();
        txtPesquisa.setPromptText("🔍 Pesquisar por Código ou Nome...");
        HBox.setHgrow(txtPesquisa, Priority.ALWAYS);
        searchBar.getChildren().add(txtPesquisa);

        ListView<LocalTrabalho> lista = new ListView<>();
        VBox.setVgrow(lista, Priority.ALWAYS);

        // Lógica de Filtro
        masterLocais.setAll(localService.listarTodos());
        FilteredList<LocalTrabalho> filteredData = new FilteredList<>(masterLocais, p -> true);

        txtPesquisa.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(local -> {
                if (newValue == null || newValue.isEmpty()) return true;
                String lowerCaseFilter = newValue.toLowerCase();
                return local.getCodigo().toLowerCase().contains(lowerCaseFilter) ||
                        local.getDescricao().toLowerCase().contains(lowerCaseFilter);
            });
        });

        lista.setItems(filteredData);
        lista.setCellFactory(param -> new ListCell<>() {
            @Override protected void updateItem(LocalTrabalho item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setGraphic(null); }
                else {
                    VBox vBox = new VBox(2);
                    Label lblCod = new Label(item.getCodigo());
                    lblCod.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-accent;");
                    Label lblDesc = new Label(item.getDescricao());

                    vBox.getChildren().addAll(lblCod, lblDesc);
                    setGraphic(vBox);
                }
            }
        });

        // Eventos
        lista.getSelectionModel().selectedItemProperty().addListener((o, old, novo) -> {
            if (novo != null) {
                idLocalEdit = novo.getId();
                txtCodigo.setText(novo.getCodigo());
                txtDesc.setText(novo.getDescricao());
                btnSalvar.setText("Atualizar");
                configurarBotaoAnimado(btnSalvar, "#2980b9");
                btnExcluir.setDisable(false);
            }
        });

        btnExcel.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel", "*.xlsx"));
            File f = fc.showOpenDialog(null);
            if (f != null) {
                try {
                    String res = localService.importarExcel(f);
                    mostrarAlerta("Importação", res);
                    masterLocais.setAll(localService.listarTodos());
                    btnNovo.fire();
                } catch (Exception ex) { mostrarAlerta("Erro", ex.getMessage()); }
            }
        });

        btnNovo.setOnAction(e -> {
            idLocalEdit = null; txtCodigo.clear(); txtDesc.clear();
            btnSalvar.setText("Salvar");
            configurarBotaoAnimado(btnSalvar, "#27ae60");
            btnExcluir.setDisable(true);
            lista.getSelectionModel().clearSelection();
            txtPesquisa.clear();
        });

        btnSalvar.setOnAction(e -> {
            try {
                LocalTrabalho l = new LocalTrabalho(idLocalEdit, txtCodigo.getText(), txtDesc.getText());
                localService.salvar(l);
                btnNovo.fire();
                mostrarAlerta("Sucesso", "Local salvo.");
                masterLocais.setAll(localService.listarTodos());
            } catch (Exception ex) { mostrarAlerta("Erro", ex.getMessage()); }
        });

        btnExcluir.setOnAction(e -> {
            LocalTrabalho sel = lista.getSelectionModel().getSelectedItem();
            if (sel != null) {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Excluir local '" + sel.getDescricao() + "'?", ButtonType.YES, ButtonType.NO);
                confirm.showAndWait().ifPresent(resp -> {
                    if (resp == ButtonType.YES) {
                        try {
                            localService.deletar(sel.getId());
                            btnNovo.fire();
                            masterLocais.setAll(localService.listarTodos());
                            mostrarAlerta("Sucesso", "Local removido.");
                        } catch (Exception ex) { mostrarAlerta("Erro", ex.getMessage()); }
                    }
                });
            }
        });

        listPanel.getChildren().addAll(searchBar, lista);
        container.getChildren().addAll(formPanel, listPanel);
        return container;
    }

    // --- HELPERS VISUAIS ---

    private Label criarLabelCampo(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("label-campo");
        return l;
    }

    private void configurarBotaoAnimado(Button btn, String corHex) {
        btn.getStyleClass().add("button");
        btn.setStyle("-fx-background-color: " + corHex + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");

        btn.setOnMouseEntered(e -> {
            if(!btn.isDisabled()) {
                btn.setScaleX(1.03);
                btn.setScaleY(1.03);
                btn.setEffect(new DropShadow(10, Color.rgb(0,0,0,0.2)));
            }
        });
        btn.setOnMouseExited(e -> {
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
            btn.setEffect(null);
        });
    }

    private void mostrarAlerta(String titulo, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}