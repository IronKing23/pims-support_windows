package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.Funcionario;
import com.uendel.pimssupport.service.FuncionarioService;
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
import java.util.Optional;

@Component
public class TelaFuncionarios {

    @Autowired
    private FuncionarioService service;

    private Long idEdicao = null;
    private ObservableList<Funcionario> masterData = FXCollections.observableArrayList();

    // Campos para controle
    private TextField txtMatricula;
    private TextField txtNome;
    private TextField txtCargo;
    private Button btnSalvar;
    private Button btnExcluir;

    public VBox render() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(20));
        layout.getStyleClass().add("painel-fundo"); // Fundo do tema

        // --- 1. CABEÇALHO ---
        HBox header = new HBox();
        header.setPadding(new Insets(15));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("card");

        Label titulo = new Label("Gestão de Funcionários (RH)");
        titulo.getStyleClass().add("titulo-grande");

        Label subTitulo = new Label("Cadastro e controle de colaboradores.");
        subTitulo.getStyleClass().add("texto-comum");
        subTitulo.setStyle("-fx-opacity: 0.6; -fx-font-size: 12px;");

        VBox titulos = new VBox(2, titulo, subTitulo);
        header.getChildren().add(titulos);

        // --- 2. CONTEÚDO (SPLIT: FORMULÁRIO | LISTA) ---
        HBox content = new HBox(20);
        content.setAlignment(Pos.TOP_LEFT);

        VBox formPanel = criarFormulario();
        VBox listPanel = criarPainelLista();

        // O Formulário ocupa 40%, a Lista ocupa 60%
        HBox.setHgrow(formPanel, Priority.ALWAYS);
        HBox.setHgrow(listPanel, Priority.ALWAYS);
        formPanel.setPrefWidth(400);

        content.getChildren().addAll(formPanel, listPanel);
        VBox.setVgrow(content, Priority.ALWAYS);

        layout.getChildren().addAll(header, content);
        return layout;
    }

    private VBox criarFormulario() {
        VBox form = new VBox(15);
        form.setPadding(new Insets(20));
        form.getStyleClass().add("card"); // Estilo de cartão flutuante

        Label lblForm = new Label("Dados do Colaborador");
        lblForm.getStyleClass().add("texto-destaque");
        lblForm.setStyle("-fx-font-size: 14px;");

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);

        txtMatricula = new TextField();
        txtMatricula.setPromptText("Ex: 12345");

        txtNome = new TextField();
        txtNome.setPromptText("Nome Completo");

        txtCargo = new TextField();
        txtCargo.setPromptText("Ex: Mecânico Líder");

        grid.add(criarLabelCampo("Matrícula:"), 0, 0); grid.add(txtMatricula, 1, 0);
        grid.add(criarLabelCampo("Nome:"), 0, 1); grid.add(txtNome, 1, 1);
        grid.add(criarLabelCampo("Cargo:"), 0, 2); grid.add(txtCargo, 1, 2);

        // Botões de Ação
        HBox botoes = new HBox(10);
        botoes.setAlignment(Pos.CENTER_RIGHT);
        botoes.setPadding(new Insets(10, 0, 0, 0));

        Button btnLimpar = new Button("Limpar");
        configurarBotaoAnimado(btnLimpar, "#95a5a6"); // Cinza
        btnLimpar.setOnAction(e -> limparCampos());

        btnSalvar = new Button("Salvar");
        configurarBotaoAnimado(btnSalvar, "#27ae60"); // Verde
        btnSalvar.setOnAction(e -> salvarFuncionario());

        botoes.getChildren().addAll(btnLimpar, btnSalvar);

        // Área de Exclusão (Separada)
        VBox boxDelete = new VBox(10);
        boxDelete.setAlignment(Pos.CENTER);
        boxDelete.setPadding(new Insets(10));
        boxDelete.setStyle("-fx-border-color: -color-border; -fx-border-width: 1 0 0 0; -fx-padding: 15 0 0 0;");

        btnExcluir = new Button("🗑 Excluir Selecionado");
        configurarBotaoAnimado(btnExcluir, "#c0392b"); // Vermelho
        btnExcluir.setMaxWidth(Double.MAX_VALUE);
        btnExcluir.setDisable(true); // Começa desabilitado
        btnExcluir.setOnAction(e -> excluirFuncionario());

        boxDelete.getChildren().add(btnExcluir);

        form.getChildren().addAll(lblForm, grid, botoes, boxDelete);
        return form;
    }

    private VBox criarPainelLista() {
        VBox painel = new VBox(10);
        painel.setPadding(new Insets(20));
        painel.getStyleClass().add("card");

        // Topo da Lista: Pesquisa e Importação
        HBox topBar = new HBox(10);
        topBar.setAlignment(Pos.CENTER_LEFT);

        TextField txtPesquisa = new TextField();
        txtPesquisa.setPromptText("🔍 Pesquisar por Nome ou Matrícula...");
        HBox.setHgrow(txtPesquisa, Priority.ALWAYS);

        Button btnExcel = new Button("📥 Importar Excel");
        configurarBotaoAnimado(btnExcel, "#8e44ad"); // Roxo
        btnExcel.setOnAction(e -> importarExcel());

        topBar.getChildren().addAll(txtPesquisa, btnExcel);

        // Lista
        ListView<Funcionario> lista = new ListView<>();
        // O estilo da lista já é tratado pelo CSS global (fundo transparente/card)

        masterData.setAll(service.listarTodos());
        FilteredList<Funcionario> filteredData = new FilteredList<>(masterData, p -> true);

        txtPesquisa.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredData.setPredicate(f -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String filtro = newVal.toLowerCase();
                return f.getNome().toLowerCase().contains(filtro) || f.getMatricula().contains(filtro);
            });
        });

        lista.setItems(filteredData);
        lista.setCellFactory(param -> new ListCell<>() {
            @Override protected void updateItem(Funcionario item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    // Layout Customizado para o Item da Lista
                    VBox vBox = new VBox(2);
                    Label lblNome = new Label(item.getNome());
                    lblNome.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-fg-primary;");

                    Label lblDetalhe = new Label("Matrícula: " + item.getMatricula() + " • " + item.getCargo());
                    lblDetalhe.setStyle("-fx-font-size: 11px; -fx-opacity: 0.7;");

                    vBox.getChildren().addAll(lblNome, lblDetalhe);
                    setGraphic(vBox);
                }
            }
        });

        // Evento de Seleção
        lista.getSelectionModel().selectedItemProperty().addListener((obs, old, novo) -> {
            if (novo != null) carregarParaEdicao(novo);
        });

        VBox.setVgrow(lista, Priority.ALWAYS);
        painel.getChildren().addAll(topBar, lista);
        return painel;
    }

    // --- LÓGICA DE NEGÓCIO ---

    private void carregarParaEdicao(Funcionario f) {
        idEdicao = f.getId();
        txtMatricula.setText(f.getMatricula());
        txtNome.setText(f.getNome());
        txtCargo.setText(f.getCargo());

        btnSalvar.setText("Atualizar");
        configurarBotaoAnimado(btnSalvar, "#2980b9"); // Azul
        btnExcluir.setDisable(false);
    }

    private void limparCampos() {
        idEdicao = null;
        txtMatricula.clear();
        txtNome.clear();
        txtCargo.clear();

        btnSalvar.setText("Salvar");
        configurarBotaoAnimado(btnSalvar, "#27ae60"); // Verde
        btnExcluir.setDisable(true);
    }

    private void salvarFuncionario() {
        if (idEdicao != null) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Confirmar alterações em " + txtNome.getText() + "?", ButtonType.YES, ButtonType.NO);
            if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        }

        try {
            Funcionario f = new Funcionario(idEdicao, txtMatricula.getText(), txtNome.getText(), txtCargo.getText());
            service.salvar(f);
            mostrarAlerta("Sucesso", "Dados salvos com sucesso!");
            masterData.setAll(service.listarTodos());
            limparCampos();
        } catch (Exception ex) {
            mostrarAlerta("Erro", ex.getMessage());
        }
    }

    private void excluirFuncionario() {
        if (idEdicao == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "ATENÇÃO: Excluir funcionário permanentemente?", ButtonType.YES, ButtonType.NO);
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            service.deletar(idEdicao);
            mostrarAlerta("Sucesso", "Funcionário removido.");
            masterData.setAll(service.listarTodos());
            limparCampos();
        }
    }

    private void importarExcel() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel", "*.xlsx"));
        File f = fc.showOpenDialog(null);
        if (f != null) {
            try {
                String res = service.importarExcel(f);
                mostrarAlerta("Importação", res);
                masterData.setAll(service.listarTodos());
            } catch (Exception ex) {
                mostrarAlerta("Erro", ex.getMessage());
            }
        }
    }

    // --- HELPERS VISUAIS ---

    private Label criarLabelCampo(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("label-campo"); // Usa classe do CSS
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