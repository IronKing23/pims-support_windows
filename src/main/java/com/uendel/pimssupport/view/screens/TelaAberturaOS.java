package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.*;
import com.uendel.pimssupport.service.*;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*; // Importa TextField, Button, etc.
import javafx.scene.control.Control; // <--- CORREÇÃO: Import Explícito para evitar o erro
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Callback;
import javafx.util.Duration;
import javafx.util.StringConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

@Component
public class TelaAberturaOS {

    @Autowired private MaquinaService maquinaService;
    @Autowired private LocalTrabalhoService localService;
    @Autowired private FuncionarioService funcionarioService;
    @Autowired private TipoAtendimentoService tipoService;
    @Autowired private FrenteTrabalhoService frenteService;
    @Autowired private OrdemServicoService osService;

    // Navegação (Callback para voltar)
    private Consumer<Void> onVoltar;

    // Componentes UI
    private ComboBox<Maquina> cbMaquina;
    private ComboBox<LocalTrabalho> cbLocal;
    private ComboBox<Funcionario> cbSolicitante;
    private ComboBox<Funcionario> cbMecanico;
    private ComboBox<FrenteTrabalho> cbFrente;
    private ComboBox<Prioridade> cbPrioridade;
    private ComboBox<TipoAtendimento> cbTipoAtendimento;

    private DatePicker dtAbertura;
    private TextField txtHoraAbertura;
    private TextField txtModelo;
    private TextField txtGestor;

    // Seletor de Status
    private ToggleButton btnStatusParada;
    private ToggleButton btnStatusTrabalhando;
    private ToggleGroup groupStatus;

    private TextField txtNumeroOS;
    private TextArea txtProblema;
    private Label lblNumeroOS;
    private Label lblRelogio;

    // Configura a ação de voltar
    public void setNavegacao(Consumer<Void> acaoVoltar) {
        this.onVoltar = acaoVoltar;
    }

    public VBox render() {
        VBox layout = new VBox(0);
        layout.getStyleClass().add("painel-fundo"); // Fundo do tema

        // --- 1. CABEÇALHO (Com Botão Voltar) ---
        HBox header = new HBox(20);
        header.setPadding(new Insets(15, 25, 15, 25));
        header.getStyleClass().add("card");
        header.setAlignment(Pos.CENTER_LEFT);

        // Botão Voltar
        Button btnVoltar = new Button("⬅ Voltar");
        configurarBotaoAnimado(btnVoltar, "#7f8c8d"); // Cinza
        btnVoltar.setOnAction(e -> { if (onVoltar != null) onVoltar.accept(null); });

        VBox titulos = new VBox(2);
        Label titulo = new Label("Nova Ordem de Serviço");
        titulo.getStyleClass().add("titulo-grande");
        Label subtitulo = new Label("Registro de manutenção e pendências.");
        subtitulo.getStyleClass().add("texto-comum");
        subtitulo.setStyle("-fx-font-size: 12px; -fx-opacity: 0.7;");
        titulos.getChildren().addAll(titulo, subtitulo);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Relógio
        lblRelogio = new Label();
        lblRelogio.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: -color-accent;");
        iniciarRelogio();

        header.getChildren().addAll(btnVoltar, titulos, spacer, lblRelogio);

        // --- 2. CONTEÚDO (SCROLL) ---
        ScrollPane scroll = new ScrollPane();
        scroll.setFitToWidth(true);
        // Remove borda do scroll e deixa transparente para pegar o fundo
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");

        HBox mainContent = new HBox(20);
        mainContent.setPadding(new Insets(20));
        mainContent.setAlignment(Pos.TOP_CENTER);

        VBox colEsq = criarPainelEsquerdo();
        HBox.setHgrow(colEsq, Priority.ALWAYS);

        VBox colDir = criarPainelDireito();
        HBox.setHgrow(colDir, Priority.ALWAYS);

        mainContent.getChildren().addAll(colEsq, colDir);
        scroll.setContent(mainContent);

        // --- 3. RODAPÉ (AÇÕES) ---
        HBox footer = new HBox(15);
        footer.setPadding(new Insets(15, 30, 15, 30));
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("card"); // Footer também é um card agora para consistência
        footer.setStyle("-fx-border-width: 1 0 0 0; -fx-border-radius: 0;"); // Borda só em cima

        Button btnLimpar = new Button("🧹 Limpar Campos");
        configurarBotaoAnimado(btnLimpar, "#95a5a6"); // Cinza Neutro
        btnLimpar.setOnAction(e -> limparTelaTotalmente());

        Button btnSalvar = new Button("✅ CONFIRMAR ABERTURA");
        configurarBotaoAnimado(btnSalvar, "#27ae60"); // Verde
        btnSalvar.setPrefHeight(40);
        btnSalvar.setPrefWidth(220);
        btnSalvar.setOnAction(e -> salvarOS());

        footer.getChildren().addAll(btnLimpar, btnSalvar);

        layout.getChildren().addAll(header, scroll, footer);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        return layout;
    }

    // =================================================================================
    // PAINEL ESQUERDO
    // =================================================================================
    private VBox criarPainelEsquerdo() {
        VBox card = new VBox(15);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(20));

        Label lblTitulo = new Label("1. Identificação do Equipamento");
        lblTitulo.getStyleClass().add("texto-destaque");
        lblTitulo.setStyle("-fx-font-size: 14px; -fx-border-color: -color-border; -fx-border-width: 0 0 1 0; -fx-padding: 0 0 5 0;");

        GridPane grid = new GridPane();
        grid.setHgap(15); grid.setVgap(15);

        // Data/Hora
        dtAbertura = new DatePicker(LocalDate.now());
        dtAbertura.setMaxWidth(Double.MAX_VALUE);

        txtHoraAbertura = new TextField(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));

        grid.add(criarCampo("Data do Evento", dtAbertura), 0, 0);
        grid.add(criarCampo("Hora", txtHoraAbertura), 1, 0);

        // Máquina
        cbMaquina = new ComboBox<>();
        cbMaquina.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbMaquina, maquinaService.listarTodas(), m -> m.getNumeroFrota() + " - " + m.getDescricao());
        cbMaquina.getSelectionModel().selectedItemProperty().addListener((obs, old, maquina) -> preencherDadosAutomaticos(maquina));

        VBox boxMaq = criarCampo("Frota / Equipamento (Obrigatório)", cbMaquina);
        GridPane.setColumnSpan(boxMaq, 2);
        grid.add(boxMaq, 0, 1);

        // Campos Auto
        txtModelo = new TextField(); txtModelo.setEditable(false); txtModelo.setPromptText("Auto-preenchido...");
        txtGestor = new TextField(); txtGestor.setEditable(false);

        grid.add(criarCampo("Modelo", txtModelo), 0, 2);
        grid.add(criarCampo("Gestor Responsável", txtGestor), 1, 2);

        // Local e Frente
        cbLocal = new ComboBox<>(); cbLocal.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbLocal, localService.listarTodos(), l -> l.getCodigo() + " - " + l.getDescricao());

        cbFrente = new ComboBox<>(); cbFrente.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbFrente, frenteService.listarTodas(), FrenteTrabalho::getNome);

        grid.add(criarCampo("Local / Fazenda", cbLocal), 0, 3);
        grid.add(criarCampo("Frente de Trabalho", cbFrente), 1, 3);

        card.getChildren().addAll(lblTitulo, grid);
        return card;
    }

    // =================================================================================
    // PAINEL DIREITO
    // =================================================================================
    private VBox criarPainelDireito() {
        VBox card = new VBox(15);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(20));

        Label lblTitulo = new Label("2. Diagnóstico e Status");
        lblTitulo.getStyleClass().add("texto-destaque");
        lblTitulo.setStyle("-fx-font-size: 14px; -fx-border-color: -color-border; -fx-border-width: 0 0 1 0; -fx-padding: 0 0 5 0;");

        // 1. Toggles
        HBox boxStatusSelector = new HBox(10);
        boxStatusSelector.setAlignment(Pos.CENTER);

        groupStatus = new ToggleGroup();

        btnStatusParada = new ToggleButton("🛑 PARADA (Oficina)");
        btnStatusParada.setToggleGroup(groupStatus);
        btnStatusParada.setMaxWidth(Double.MAX_VALUE);
        btnStatusParada.setPrefHeight(40);
        btnStatusParada.getStyleClass().add("button"); // Usa estilo base
        HBox.setHgrow(btnStatusParada, Priority.ALWAYS);

        btnStatusTrabalhando = new ToggleButton("⚠️ TRABALHANDO (Pendência)");
        btnStatusTrabalhando.setToggleGroup(groupStatus);
        btnStatusTrabalhando.setMaxWidth(Double.MAX_VALUE);
        btnStatusTrabalhando.setPrefHeight(40);
        btnStatusTrabalhando.getStyleClass().add("button");
        HBox.setHgrow(btnStatusTrabalhando, Priority.ALWAYS);

        boxStatusSelector.getChildren().addAll(btnStatusParada, btnStatusTrabalhando);

        // 2. Formulário
        GridPane grid = new GridPane();
        grid.setHgap(15); grid.setVgap(15);

        cbTipoAtendimento = new ComboBox<>();
        cbTipoAtendimento.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbTipoAtendimento, tipoService.listarTodos(), t -> t.getCodigo() + " - " + t.getDescricao());
        grid.add(criarCampo("Tipo de Serviço (Obrigatório)", cbTipoAtendimento), 0, 0);

        cbPrioridade = new ComboBox<>();
        cbPrioridade.getItems().addAll(Prioridade.values());
        cbPrioridade.setValue(Prioridade.ALTA);
        cbPrioridade.setMaxWidth(Double.MAX_VALUE);
        configurarCorPrioridade(cbPrioridade);
        grid.add(criarCampo("Prioridade", cbPrioridade), 1, 0);

        cbMecanico = new ComboBox<>(); cbMecanico.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbMecanico, funcionarioService.listarTodos(), f -> f.getMatricula() + " - " + f.getNome());

        cbSolicitante = new ComboBox<>(); cbSolicitante.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbSolicitante, funcionarioService.listarTodos(), f -> f.getMatricula() + " - " + f.getNome());

        grid.add(criarCampo("Mecânico (Opcional)", cbMecanico), 0, 1);
        grid.add(criarCampo("Solicitante", cbSolicitante), 1, 1);

        txtNumeroOS = new TextField();
        lblNumeroOS = new Label("Número OS (Papel)");
        grid.add(criarCampoLabelDinamico(lblNumeroOS, txtNumeroOS), 0, 2);

        txtProblema = new TextArea();
        txtProblema.setPromptText("Descreva o defeito, vazamento ou serviço realizado...");
        txtProblema.setWrapText(true);
        txtProblema.setPrefRowCount(4);

        VBox boxDesc = criarCampo("Descrição do Problema", txtProblema);
        GridPane.setColumnSpan(boxDesc, 2);
        grid.add(boxDesc, 0, 3);

        // Listeners
        groupStatus.selectedToggleProperty().addListener((obs, old, novo) -> atualizarEstiloStatus());
        btnStatusParada.setSelected(true);
        atualizarEstiloStatus();

        card.getChildren().addAll(lblTitulo, boxStatusSelector, grid);
        return card;
    }

    // --- LÓGICA VISUAL ---

    private void iniciarRelogio() {
        Timeline clock = new Timeline(new KeyFrame(Duration.ZERO, e -> {
            lblRelogio.setText(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        }), new KeyFrame(Duration.seconds(1)));
        clock.setCycleCount(Animation.INDEFINITE);
        clock.play();
    }

    private void atualizarEstiloStatus() {
        if (txtNumeroOS == null || cbPrioridade == null || lblNumeroOS == null) return;

        // Estilo Base do Toggle (Reset)
        String styleBase = "-fx-background-radius: 5; -fx-font-weight: bold; -fx-cursor: hand; -fx-border-width: 2;";

        if (btnStatusParada.isSelected()) {
            // Estilo Ativo Parada (Vermelho)
            btnStatusParada.setStyle(styleBase + "-fx-background-color: #ffebee; -fx-text-fill: #c0392b; -fx-border-color: #c0392b;");
            btnStatusTrabalhando.setStyle(styleBase + "-fx-background-color: transparent; -fx-text-fill: -color-fg-secondary; -fx-border-color: -color-border;");
            btnStatusTrabalhando.setOpacity(0.6);
            btnStatusParada.setOpacity(1.0);

            lblNumeroOS.setText("Número OS (Obrigatório)");
            txtNumeroOS.clear();
            txtNumeroOS.setDisable(false);
            cbPrioridade.setValue(Prioridade.ALTA);
        } else {
            // Estilo Ativo Trabalhando (Laranja)
            btnStatusTrabalhando.setStyle(styleBase + "-fx-background-color: #fff3e0; -fx-text-fill: #f39c12; -fx-border-color: #f39c12;");
            btnStatusParada.setStyle(styleBase + "-fx-background-color: transparent; -fx-text-fill: -color-fg-secondary; -fx-border-color: -color-border;");
            btnStatusParada.setOpacity(0.6);
            btnStatusTrabalhando.setOpacity(1.0);

            lblNumeroOS.setText("Nº Automático (Pendência)");
            txtNumeroOS.setText("PEND-AUTO");
            txtNumeroOS.setDisable(true);
            cbPrioridade.setValue(Prioridade.BAIXA);
        }
    }

    // --- HELPERS VISUAIS (NOVO PADRÃO) ---

    private void configurarBotaoAnimado(Button btn, String corHex) {
        btn.getStyleClass().add("button");
        btn.setStyle("-fx-background-color: " + corHex + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");

        btn.setOnMouseEntered(e -> {
            btn.setScaleX(1.03);
            btn.setScaleY(1.03);
            btn.setEffect(new DropShadow(10, Color.rgb(0,0,0,0.2)));
        });
        btn.setOnMouseExited(e -> {
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
            btn.setEffect(null);
        });
    }

    private VBox criarCampo(String labelText, javafx.scene.Node campo) {
        Label l = new Label(labelText);
        l.getStyleClass().add("label-campo");
        VBox v = new VBox(5, l, campo);
        HBox.setHgrow(v, Priority.ALWAYS);
        return v;
    }

    private VBox criarCampoLabelDinamico(Label labelObj, javafx.scene.Node campo) {
        labelObj.getStyleClass().add("label-campo");
        return new VBox(5, labelObj, campo);
    }

    // --- LÓGICA DE DADOS ---

    private void preencherDadosAutomaticos(Maquina maquina) {
        if (maquina != null) {
            txtModelo.setText(maquina.getDescricao());
            txtGestor.setText(maquina.getGestorResponsavel());
            if (maquina.getFrenteTrabalho() != null) selecionarFrenteNoCombo(maquina.getFrenteTrabalho());
        } else {
            txtModelo.clear(); txtGestor.clear();
        }
    }

    private void selecionarFrenteNoCombo(String nomeFrente) {
        cbFrente.getItems().stream().filter(f -> f.getNome().equals(nomeFrente)).findFirst().ifPresent(f -> cbFrente.getSelectionModel().select(f));
    }

    private void salvarOS() {
        boolean erro = false;
        erro |= validarCampo(cbMaquina);
        erro |= validarCampo(cbLocal);
        erro |= validarCampo(cbTipoAtendimento);
        erro |= validarCampo(cbFrente);

        if (btnStatusParada.isSelected()) {
            erro |= validarCampo(txtNumeroOS);
        }

        if (erro) {
            mostrarAlerta("Campos Obrigatórios", "Por favor, preencha os campos destacados.");
            return;
        }

        try {
            OrdemServico os = new OrdemServico();
            LocalDate data = dtAbertura.getValue();
            String horaStr = txtHoraAbertura.getText();
            os.setDataAbertura(LocalDateTime.of(data, LocalTime.parse(horaStr)));

            os.setMaquina(cbMaquina.getValue());
            os.setLocal(cbLocal.getValue());
            os.setTipoAtendimento(cbTipoAtendimento.getValue());
            os.setFrenteTrabalho(cbFrente.getValue());
            os.setMecanicoResponsavel(cbMecanico.getValue());
            os.setSolicitante(cbSolicitante.getValue() != null ? cbSolicitante.getValue().getNome() : null);
            os.setGestorNaEpoca(txtGestor.getText());
            os.setDescricaoProblema(txtProblema.getText());
            os.setStatus(StatusOrdem.ABERTA);
            os.setPrioridade(cbPrioridade.getValue());

            if (btnStatusParada.isSelected()) {
                os.setTipo(TipoManutencao.PARADA_OFICINA);
                os.setNumeroOS(txtNumeroOS.getText());
            } else {
                os.setTipo(TipoManutencao.TRABALHANDO);
            }

            OrdemServico resultado = osService.abrirOS(os);
            mostrarAlerta("Sucesso", "Ordem/Pendência aberta com sucesso!\nNúmero: " + resultado.getNumeroOS());

            // Pergunta se quer voltar para o menu ou continuar abrindo
            if (onVoltar != null) onVoltar.accept(null);
            else limparTelaTotalmente();

        } catch (Exception ex) { mostrarAlerta("Erro Crítico", ex.getMessage()); }
    }

    private void limparTelaTotalmente() {
        dtAbertura.setValue(LocalDate.now());
        txtHoraAbertura.setText(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        cbMaquina.setValue(null);
        cbLocal.setValue(null);
        cbSolicitante.setValue(null);
        cbMecanico.setValue(null);
        cbFrente.setValue(null);
        cbTipoAtendimento.setValue(null);
        txtModelo.clear(); txtGestor.clear(); txtNumeroOS.clear(); txtProblema.clear();
        btnStatusParada.setSelected(true);
        cbMaquina.setStyle(null); cbLocal.setStyle(null); cbFrente.setStyle(null); cbTipoAtendimento.setStyle(null); txtNumeroOS.setStyle(null);
    }

    // --- MÉTODO CORRIGIDO (COM IMPORT DE CONTROL) ---
    private boolean validarCampo(Control campo) {
        boolean invalido = false;
        if (campo instanceof ComboBox) invalido = ((ComboBox<?>) campo).getValue() == null;
        if (campo instanceof TextField) invalido = ((TextField) campo).getText().trim().isEmpty();

        if (invalido) {
            campo.setStyle("-fx-border-color: #c0392b; -fx-border-width: 1;");
            // Efeito visual de "tremor" ou brilho poderia ser adicionado aqui
        } else {
            campo.setStyle(null);
        }
        return invalido;
    }

    private <T> void configurarComboPesquisavel(ComboBox<T> comboBox, List<T> dadosIniciais, Function<T, String> conversorTexto) {
        ObservableList<T> masterData = FXCollections.observableArrayList(dadosIniciais);
        FilteredList<T> filteredData = new FilteredList<>(masterData, p -> true);
        comboBox.setItems(filteredData);
        comboBox.setEditable(true);
        comboBox.setConverter(new StringConverter<T>() {
            @Override public String toString(T object) { return object == null ? "" : conversorTexto.apply(object); }
            @Override public T fromString(String string) { return comboBox.getItems().stream().filter(i -> conversorTexto.apply(i).equals(string)).findFirst().orElse(null); }
        });
        comboBox.getEditor().textProperty().addListener((obs, old, novo) -> {
            Platform.runLater(() -> {
                if (comboBox.getValue() != null && conversorTexto.apply(comboBox.getValue()).equals(novo)) return;
                filteredData.setPredicate(item -> (novo == null || novo.isEmpty()) || conversorTexto.apply(item).toLowerCase().contains(novo.toLowerCase()));
                if (!filteredData.isEmpty() && !comboBox.isShowing()) comboBox.show();
            });
        });
    }

    private void configurarCorPrioridade(ComboBox<Prioridade> cb) {
        Callback<ListView<Prioridade>, ListCell<Prioridade>> factory = p -> new ListCell<>() {
            @Override protected void updateItem(Prioridade item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setGraphic(null); }
                else {
                    setText(item.name());
                    Circle c = new Circle(5);
                    if(item==Prioridade.ALTA) c.setFill(Color.RED);
                    else if(item==Prioridade.MEDIA) c.setFill(Color.ORANGE);
                    else c.setFill(Color.GREEN);
                    setGraphic(c);
                    setStyle("-fx-text-fill: -color-fg-primary;");
                }
            }
        };
        cb.setCellFactory(factory); cb.setButtonCell(factory.call(null));
    }

    private void mostrarAlerta(String titulo, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo); alert.setHeaderText(null); alert.setContentText(msg); alert.showAndWait();
    }
}