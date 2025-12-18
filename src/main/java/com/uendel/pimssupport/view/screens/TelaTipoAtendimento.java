package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.TipoAtendimento;
import com.uendel.pimssupport.service.TipoAtendimentoService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.Optional;

@Component
public class TelaTipoAtendimento {

    @Autowired
    private TipoAtendimentoService service;

    private Long idEdicao = null;
    private ObservableList<TipoAtendimento> masterData = FXCollections.observableArrayList();

    // Campos
    private TextField txtCodigo;
    private TextField txtDesc;
    private ColorPicker colorPicker;
    private Button btnSalvar;
    private Button btnExcluir;

    public VBox render() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(20));
        layout.getStyleClass().add("painel-fundo"); // Fundo do tema

        // --- 1. CABEÇALHO ---
        HBox header = new HBox();
        header.setPadding(new Insets(20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("card");

        Label titulo = new Label("Tipos de Atendimento");
        titulo.getStyleClass().add("titulo-grande");

        Label subTitulo = new Label("Categorias de serviço para a oficina (Ex: Mecânica, Elétrica).");
        subTitulo.getStyleClass().add("texto-comum");
        subTitulo.setStyle("-fx-opacity: 0.6; -fx-font-size: 12px;");

        VBox titulos = new VBox(2, titulo, subTitulo);
        header.getChildren().add(titulos);

        // --- 2. CONTEÚDO (FORMULÁRIO + LISTA) ---
        HBox content = new HBox(20);
        content.setAlignment(Pos.TOP_LEFT);

        VBox formPanel = criarFormulario();
        VBox listPanel = criarPainelLista();

        // Proporção: Form 35% | Lista 65%
        HBox.setHgrow(formPanel, Priority.ALWAYS);
        HBox.setHgrow(listPanel, Priority.ALWAYS);
        formPanel.setPrefWidth(350);

        content.getChildren().addAll(formPanel, listPanel);
        VBox.setVgrow(content, Priority.ALWAYS);

        layout.getChildren().addAll(header, content);
        return layout;
    }

    private VBox criarFormulario() {
        VBox form = new VBox(15);
        form.setPadding(new Insets(20));
        form.getStyleClass().add("card");

        Label lblForm = new Label("Dados do Tipo");
        lblForm.getStyleClass().add("texto-destaque");

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(15);

        txtCodigo = new TextField();
        txtCodigo.setPromptText("Ex: 10");

        txtDesc = new TextField();
        txtDesc.setPromptText("Ex: MECÂNICA");

        colorPicker = new ColorPicker(Color.GRAY);
        colorPicker.setMaxWidth(Double.MAX_VALUE);
        colorPicker.getStyleClass().add("button"); // Estilo consistente

        grid.add(criarLabelCampo("Código:"), 0, 0); grid.add(txtCodigo, 1, 0);
        grid.add(criarLabelCampo("Descrição:"), 0, 1); grid.add(txtDesc, 1, 1);
        grid.add(criarLabelCampo("Cor Visual:"), 0, 2); grid.add(colorPicker, 1, 2);

        // Botões de Ação
        HBox botoes = new HBox(10);
        botoes.setAlignment(Pos.CENTER_RIGHT);

        Button btnLimpar = new Button("Limpar");
        configurarBotaoAnimado(btnLimpar, "#95a5a6"); // Cinza
        btnLimpar.setOnAction(e -> limparCampos());

        btnSalvar = new Button("Salvar");
        configurarBotaoAnimado(btnSalvar, "#27ae60"); // Verde
        btnSalvar.setOnAction(e -> salvarTipo());

        botoes.getChildren().addAll(btnLimpar, btnSalvar);

        // Botão Excluir Separado
        btnExcluir = new Button("🗑 Excluir Selecionado");
        configurarBotaoAnimado(btnExcluir, "#c0392b"); // Vermelho
        btnExcluir.setMaxWidth(Double.MAX_VALUE);
        btnExcluir.setDisable(true);
        btnExcluir.setOnAction(e -> excluirTipo());

        form.getChildren().addAll(lblForm, new Separator(), grid, botoes, new Separator(), btnExcluir);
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
        txtPesquisa.setPromptText("🔍 Pesquisar Tipo...");
        HBox.setHgrow(txtPesquisa, Priority.ALWAYS);

        Button btnExcel = new Button("📥 Importar Excel");
        configurarBotaoAnimado(btnExcel, "#8e44ad"); // Roxo
        btnExcel.setOnAction(e -> importarExcel());

        topBar.getChildren().addAll(txtPesquisa, btnExcel);

        // Lista
        ListView<TipoAtendimento> lista = new ListView<>();
        VBox.setVgrow(lista, Priority.ALWAYS);

        // Dados e Filtro
        masterData.setAll(service.listarTodos());
        FilteredList<TipoAtendimento> filteredData = new FilteredList<>(masterData, p -> true);

        txtPesquisa.textProperty().addListener((obs, old, novo) -> {
            filteredData.setPredicate(t -> {
                if (novo == null || novo.isEmpty()) return true;
                String filtro = novo.toLowerCase();
                return t.getDescricao().toLowerCase().contains(filtro) || t.getCodigo().contains(filtro);
            });
        });
        lista.setItems(filteredData);

        // Cell Factory Customizada (Bolinha colorida)
        lista.setCellFactory(param -> new ListCell<>() {
            @Override protected void updateItem(TipoAtendimento item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null); setGraphic(null);
                } else {
                    HBox cellBox = new HBox(10);
                    cellBox.setAlignment(Pos.CENTER_LEFT);

                    // Indicador de cor
                    Circle corCircle = new Circle(6);
                    try { corCircle.setFill(Color.web(item.getCorHex())); } catch (Exception e) { corCircle.setFill(Color.GRAY); }

                    Label lblTexto = new Label("[" + item.getCodigo() + "] " + item.getDescricao());
                    lblTexto.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-fg-primary;");

                    cellBox.getChildren().addAll(corCircle, lblTexto);
                    setGraphic(cellBox);
                }
            }
        });

        // Seleção
        lista.getSelectionModel().selectedItemProperty().addListener((obs, old, novo) -> {
            if (novo != null) carregarParaEdicao(novo);
        });

        painel.getChildren().addAll(topBar, lista);
        return painel;
    }

    // --- LÓGICA ---

    private void carregarParaEdicao(TipoAtendimento t) {
        idEdicao = t.getId();
        txtCodigo.setText(t.getCodigo());
        txtDesc.setText(t.getDescricao());
        try { colorPicker.setValue(Color.web(t.getCorHex())); } catch (Exception e) { colorPicker.setValue(Color.GRAY); }

        btnSalvar.setText("Atualizar");
        configurarBotaoAnimado(btnSalvar, "#2980b9"); // Azul
        btnExcluir.setDisable(false);
    }

    private void limparCampos() {
        idEdicao = null;
        txtCodigo.clear(); txtDesc.clear(); colorPicker.setValue(Color.GRAY);

        btnSalvar.setText("Salvar");
        configurarBotaoAnimado(btnSalvar, "#27ae60"); // Verde
        btnExcluir.setDisable(true);
    }

    private void salvarTipo() {
        try {
            String hex = toHexString(colorPicker.getValue());
            TipoAtendimento t = new TipoAtendimento(idEdicao, txtCodigo.getText(), txtDesc.getText(), hex);
            service.salvar(t);
            masterData.setAll(service.listarTodos());
            mostrarAlerta("Sucesso", "Tipo de atendimento salvo!");
            limparCampos();
        } catch (Exception ex) { mostrarAlerta("Erro", ex.getMessage()); }
    }

    private void excluirTipo() {
        if (idEdicao == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Excluir o tipo '" + txtDesc.getText() + "'?", ButtonType.YES, ButtonType.NO);
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            service.deletar(idEdicao);
            masterData.setAll(service.listarTodos());
            mostrarAlerta("Sucesso", "Item removido.");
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
                mostrarAlerta("Resultado", res);
                masterData.setAll(service.listarTodos());
            } catch (Exception ex) { mostrarAlerta("Erro", ex.getMessage()); }
        }
    }

    // --- HELPERS ---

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
                btn.setScaleX(1.03); btn.setScaleY(1.03);
                btn.setEffect(new DropShadow(10, Color.rgb(0,0,0,0.2)));
            }
        });
        btn.setOnMouseExited(e -> {
            btn.setScaleX(1.0); btn.setScaleY(1.0);
            btn.setEffect(null);
        });
    }

    private String toHexString(Color color) {
        return String.format("#%02X%02X%02X",
                (int)(color.getRed()*255), (int)(color.getGreen()*255), (int)(color.getBlue()*255));
    }

    private void mostrarAlerta(String titulo, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo); alert.setHeaderText(null); alert.setContentText(msg); alert.showAndWait();
    }
}