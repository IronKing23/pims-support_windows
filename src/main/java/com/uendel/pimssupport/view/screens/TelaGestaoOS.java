package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.*;
import com.uendel.pimssupport.service.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

@Component
public class TelaGestaoOS {

    @Autowired private OrdemServicoService osService;
    @Autowired private LocalTrabalhoService localService;
    @Autowired private FrenteTrabalhoService frenteService;
    @Autowired private FuncionarioService funcionarioService;
    @Autowired private TipoAtendimentoService tipoService;
    @Autowired private MaquinaService maquinaService;
    @Autowired private PdfService pdfService;

    // Navegação
    private Consumer<Void> onVoltar;

    // UI Components
    private TableView<OrdemServico> tabela;
    private TextField txtPesquisa;
    private CheckBox chkVerConcluidos;
    private ToggleGroup toggleFiltroStatus;

    private StackPane containerDireito;
    private VBox conteudoDetalhes;
    private VBox mensagemVazia;

    private OrdemServico osSelecionada;

    // Campos do Formulário
    private DatePicker dtAbertura;
    private TextField txtHoraAbertura;
    private ComboBox<Maquina> cbMaquina;
    private ComboBox<LocalTrabalho> cbLocal;
    private ComboBox<FrenteTrabalho> cbFrente;
    private ComboBox<Funcionario> cbMecanico;
    private ComboBox<Funcionario> cbSolicitante;
    private ComboBox<TipoAtendimento> cbTipoServico;
    private ComboBox<Prioridade> cbPrioridade;
    private ComboBox<TipoManutencao> cbTipoManutencao;
    private TextArea txtDescricao;
    private ListView<HistoricoOS> listaHistorico;

    private Label lblTituloOS;
    private Label lblStatusBadge;
    private Button btnImprimir; // Referência para habilitar/desabilitar

    // Dados da Tabela
    private ObservableList<OrdemServico> masterDataOS = FXCollections.observableArrayList();
    private FilteredList<OrdemServico> filteredDataOS;

    public void setNavegacao(Consumer<Void> acaoVoltar) {
        this.onVoltar = acaoVoltar;
    }

    /**
     * Recebe uma ordem de serviço de outra tela (ex: Painel) e abre a edição.
     */
    public void editarOrdemExterna(OrdemServico os) {
        if (os == null) return;
        configurarFiltragemTabela();
        for (OrdemServico item : tabela.getItems()) {
            if (item.getId().equals(os.getId())) {
                tabela.getSelectionModel().select(item);
                tabela.scrollTo(item);
                break;
            }
        }
        mostrarDetalhes(os);
    }

    public VBox render() {
        VBox layout = new VBox(0);
        layout.getStyleClass().add("painel-fundo");

        // --- 1. CABEÇALHO (Com Voltar) ---
        HBox header = new HBox(20);
        header.setPadding(new Insets(15, 25, 15, 25));
        header.getStyleClass().add("card");
        header.setAlignment(Pos.CENTER_LEFT);

        Button btnVoltar = new Button("⬅ Voltar");
        configurarBotaoAnimado(btnVoltar, "#7f8c8d");
        btnVoltar.setOnAction(e -> { if (onVoltar != null) onVoltar.accept(null); });

        VBox titulos = new VBox(2);
        Label titulo = new Label("Gerenciamento de Ordens");
        titulo.getStyleClass().add("titulo-grande");
        Label sub = new Label("Edite, finalize ou imprima ordens de serviço.");
        sub.getStyleClass().add("texto-comum");
        sub.setStyle("-fx-opacity: 0.7; -fx-font-size: 12px;");
        titulos.getChildren().addAll(titulo, sub);

        header.getChildren().addAll(btnVoltar, titulos);

        // --- 2. CONTEÚDO (SPLIT PANE) ---
        SplitPane split = new SplitPane();
        split.setStyle("-fx-background-color: transparent; -fx-padding: 10;");
        // Remove a borda padrão do split pane
        split.getStyleClass().add("split-pane-modern");

        split.getItems().addAll(criarPainelLista(), criarContainerDireito());
        split.setDividerPositions(0.38);

        VBox.setVgrow(split, Priority.ALWAYS);
        layout.getChildren().addAll(header, split);

        // Carrega dados iniciais
        configurarFiltragemTabela();

        return layout;
    }

    // =================================================================================
    // PAINEL ESQUERDO: LISTA
    // =================================================================================
    private VBox criarPainelLista() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(0, 10, 0, 0));

        // Filtros
        HBox boxFiltros = new HBox(5);
        boxFiltros.setAlignment(Pos.CENTER_LEFT);
        toggleFiltroStatus = new ToggleGroup();
        boxFiltros.getChildren().addAll(
                criarToggle("Todas", "ALL", true),
                criarToggle("Abertas", "ABERTA", false),
                criarToggle("Andamento", "EM_ANDAMENTO", false)
        );

        chkVerConcluidos = new CheckBox("Ver Histórico (Encerradas)");
        chkVerConcluidos.setStyle("-fx-font-size: 11px; -fx-text-fill: -color-fg-secondary;");

        txtPesquisa = new TextField();
        txtPesquisa.setPromptText("🔍 Buscar OS, Frota, Tipo...");

        // Tabela
        tabela = new TableView<>();
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabela.setStyle("-fx-fixed-cell-size: 60px; -fx-background-color: transparent;");

        // Coluna 1: Informações
        TableColumn<OrdemServico, OrdemServico> colInfo = new TableColumn<>("Ordens Registradas");
        colInfo.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue()));
        colInfo.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(OrdemServico os, boolean empty) {
                super.updateItem(os, empty);
                if (empty || os == null) { setGraphic(null); setText(null); setStyle(""); }
                else {
                    VBox vBox = new VBox(3);
                    vBox.setAlignment(Pos.CENTER_LEFT);

                    Label lblOS = new Label(os.getNumeroOS());
                    lblOS.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: -color-fg-primary;");

                    Label lblFrota = new Label("🚜 " + os.getMaquina().getNumeroFrota() + " - " + os.getMaquina().getDescricao());
                    lblFrota.setStyle("-fx-font-size: 11px; -fx-opacity: 0.8; -fx-text-fill: -color-fg-secondary;");

                    vBox.getChildren().addAll(lblOS, lblFrota);
                    setGraphic(vBox);

                    // Borda lateral colorida baseada no Tipo
                    String corBorda = "#95a5a6";
                    if (os.getTipoAtendimento() != null && os.getTipoAtendimento().getCorHex() != null) {
                        corBorda = os.getTipoAtendimento().getCorHex();
                    }
                    setStyle("-fx-border-color: " + corBorda + "; -fx-border-width: 0 0 0 5; -fx-padding: 0 0 0 10;");
                }
            }
        });

        // Coluna 2: Status
        TableColumn<OrdemServico, OrdemServico> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue()));
        colStatus.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(OrdemServico os, boolean empty) {
                super.updateItem(os, empty);
                if (empty || os == null) { setGraphic(null); setText(null); }
                else {
                    String textoStatus = os.getStatus().name();
                    String cor = "#7f8c8d";

                    if(os.getStatus() == StatusOrdem.AGUARDANDO_PECAS) {
                        textoStatus = "PAUSADA";
                        cor = "#8e44ad"; // Roxo
                    } else if (os.getStatus() == StatusOrdem.ABERTA) cor = "#c0392b"; // Vermelho
                    else if (os.getStatus() == StatusOrdem.EM_ANDAMENTO) cor = "#f39c12"; // Laranja
                    else if (os.getStatus() == StatusOrdem.CONCLUIDA) cor = "#27ae60"; // Verde

                    Label badge = new Label(textoStatus);
                    badge.setAlignment(Pos.CENTER);
                    badge.setPadding(new Insets(3, 8, 3, 8));
                    badge.setStyle("-fx-background-radius: 10; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 9px; -fx-background-color: " + cor + ";");

                    setGraphic(badge); setAlignment(Pos.CENTER);
                }
            }
        });

        colInfo.prefWidthProperty().bind(tabela.widthProperty().multiply(0.70));
        colStatus.prefWidthProperty().bind(tabela.widthProperty().multiply(0.28));

        tabela.getColumns().addAll(colInfo, colStatus);

        // Eventos
        configurarFiltragemTabela();
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, old, novo) -> {
            if (novo != null) mostrarDetalhes(novo); else mostrarVazio();
        });
        toggleFiltroStatus.selectedToggleProperty().addListener((o, old, novo) -> atualizarTabela());
        chkVerConcluidos.selectedProperty().addListener((o, old, novo) -> atualizarTabela());

        box.getChildren().addAll(boxFiltros, chkVerConcluidos, txtPesquisa, tabela);
        VBox.setVgrow(tabela, Priority.ALWAYS);
        return box;
    }

    private ToggleButton criarToggle(String texto, String userData, boolean selected) {
        ToggleButton tb = new ToggleButton(texto);
        tb.setUserData(userData);
        tb.setToggleGroup(toggleFiltroStatus);
        tb.setSelected(selected);
        tb.getStyleClass().add("button"); // Herda estilo base
        tb.setStyle("-fx-font-size: 11px; -fx-padding: 5 10;");
        return tb;
    }

    // =================================================================================
    // PAINEL DIREITO: DETALHES
    // =================================================================================
    private StackPane criarContainerDireito() {
        containerDireito = new StackPane();
        containerDireito.getStyleClass().add("card");
        containerDireito.setPadding(new Insets(0)); // Padding interno controlado pelo conteúdo

        mensagemVazia = new VBox(15);
        mensagemVazia.setAlignment(Pos.CENTER);
        Label icon = new Label("📋"); icon.setStyle("-fx-font-size: 48px;");
        Label msg = new Label("Selecione uma Ordem de Serviço\npara ver os detalhes e editar.");
        msg.setStyle("-fx-opacity: 0.6; -fx-font-size: 14px; -fx-text-alignment: center; -fx-text-fill: -color-fg-secondary;");
        mensagemVazia.getChildren().addAll(icon, msg);

        conteudoDetalhes = criarLayoutDetalhes();
        conteudoDetalhes.setVisible(false);

        containerDireito.getChildren().addAll(mensagemVazia, conteudoDetalhes);
        return containerDireito;
    }

    private void mostrarVazio() {
        mensagemVazia.setVisible(true);
        conteudoDetalhes.setVisible(false);
        osSelecionada = null;
        if(btnImprimir != null) btnImprimir.setDisable(true);
    }

    private void mostrarDetalhes(OrdemServico os) {
        mensagemVazia.setVisible(false);
        conteudoDetalhes.setVisible(true);
        this.osSelecionada = os;
        if(btnImprimir != null) btnImprimir.setDisable(false);
        carregarDadosFormulario(os);
    }

    private VBox criarLayoutDetalhes() {
        VBox layout = new VBox(0);

        // --- Header Detalhes ---
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(15, 20, 15, 20));
        header.setStyle("-fx-border-color: -color-border; -fx-border-width: 0 0 1 0;");

        lblTituloOS = new Label("OS #---");
        lblTituloOS.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        lblTituloOS.setStyle("-fx-text-fill: -color-fg-primary;");

        lblStatusBadge = new Label("STATUS");

        btnImprimir = new Button("🖨 Imprimir PDF");
        configurarBotaoAnimado(btnImprimir, "#8e44ad"); // Roxo
        btnImprimir.setPrefHeight(30);
        btnImprimir.setStyle(btnImprimir.getStyle() + "-fx-font-size: 11px;");
        btnImprimir.setOnAction(e -> gerarPdfComSeguranca());

        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        header.getChildren().addAll(lblTituloOS, lblStatusBadge, spacer, btnImprimir);

        // --- Scroll Content ---
        ScrollPane scroll = new ScrollPane();
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");

        VBox formContent = new VBox(20);
        formContent.setPadding(new Insets(20));

        // Formulário Grid 1
        GridPane grid1 = new GridPane(); grid1.setHgap(15); grid1.setVgap(15);

        dtAbertura = new DatePicker(); dtAbertura.setMaxWidth(Double.MAX_VALUE);
        txtHoraAbertura = new TextField(); txtHoraAbertura.setPrefWidth(80);
        grid1.add(criarCampo("Data Abertura", new HBox(5, dtAbertura, txtHoraAbertura)), 0, 0);

        cbMaquina = new ComboBox<>(); cbMaquina.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbMaquina, maquinaService.listarTodas(), m -> m.getNumeroFrota() + " - " + m.getDescricao());
        grid1.add(criarCampo("Frota", cbMaquina), 1, 0);

        cbLocal = new ComboBox<>(); cbLocal.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbLocal, localService.listarTodos(), l -> l.getCodigo() + " - " + l.getDescricao());
        grid1.add(criarCampo("Local", cbLocal), 0, 1);

        cbFrente = new ComboBox<>(); cbFrente.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbFrente, frenteService.listarTodas(), FrenteTrabalho::getNome);
        grid1.add(criarCampo("Frente", cbFrente), 1, 1);

        // Formulário Grid 2
        GridPane grid2 = new GridPane(); grid2.setHgap(15); grid2.setVgap(15);
        cbTipoServico = new ComboBox<>(); cbTipoServico.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbTipoServico, tipoService.listarTodos(), t -> t.getCodigo() + " - " + t.getDescricao());
        grid2.add(criarCampo("Tipo Serviço", cbTipoServico), 0, 0);

        cbPrioridade = new ComboBox<>(); cbPrioridade.getItems().addAll(Prioridade.values()); cbPrioridade.setMaxWidth(Double.MAX_VALUE);
        grid2.add(criarCampo("Prioridade", cbPrioridade), 1, 0);

        cbMecanico = new ComboBox<>(); cbMecanico.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbMecanico, funcionarioService.listarTodos(), f -> f.getMatricula() + " - " + f.getNome());
        grid2.add(criarCampo("Mecânico", cbMecanico), 0, 1);

        cbSolicitante = new ComboBox<>(); cbSolicitante.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbSolicitante, funcionarioService.listarTodos(), f -> f.getMatricula() + " - " + f.getNome());
        grid2.add(criarCampo("Solicitante", cbSolicitante), 1, 1);

        cbTipoManutencao = new ComboBox<>(); cbTipoManutencao.getItems().addAll(TipoManutencao.values()); cbTipoManutencao.setMaxWidth(Double.MAX_VALUE);
        grid2.add(criarCampo("Condição", cbTipoManutencao), 0, 2);

        txtDescricao = new TextArea();
        configurarTextAreaAutoResize(txtDescricao);

        Button btnSalvarEdicao = new Button("💾 Salvar Alterações");
        configurarBotaoAnimado(btnSalvarEdicao, "#2980b9"); // Azul
        btnSalvarEdicao.setMaxWidth(Double.MAX_VALUE);
        btnSalvarEdicao.setOnAction(e -> salvarEdicao());

        formContent.getChildren().addAll(
                new Label("Identificação"), grid1, new Separator(),
                new Label("Dados do Serviço"), grid2, new Separator(),
                new Label("Descrição do Problema"), txtDescricao,
                btnSalvarEdicao, new Separator()
        );
        scroll.setContent(formContent);

        // --- BARRA DE AÇÕES (INFERIOR) ---
        HBox boxAcoes = new HBox(15);
        boxAcoes.setPadding(new Insets(15));
        boxAcoes.setAlignment(Pos.CENTER);
        boxAcoes.getStyleClass().add("footer-bar"); // Classe do CSS

        Button btnIniciar = criarBotaoAcao("▶ Iniciar", "#3498db");
        btnIniciar.setOnAction(e -> acaoIniciar());

        Button btnPausar = criarBotaoAcao("⏸ Aguardar", "#f39c12");
        btnPausar.setOnAction(e -> acaoPausar());

        Button btnConcluir = criarBotaoAcao("✅ Concluir", "#27ae60");
        btnConcluir.setOnAction(e -> acaoConcluir());

        Button btnExcluir = criarBotaoAcao("🗑 Excluir", "#c0392b");
        btnExcluir.setOnAction(e -> acaoExcluir());

        boxAcoes.getChildren().addAll(btnIniciar, btnPausar, btnConcluir, btnExcluir);

        // Histórico (Expansível)
        TitledPane tpHist = new TitledPane("Histórico de Eventos", new VBox());
        tpHist.setExpanded(false);
        listaHistorico = new ListView<>();
        listaHistorico.setPrefHeight(150);
        tpHist.setContent(listaHistorico);

        layout.getChildren().addAll(header, scroll, boxAcoes, tpHist);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return layout;
    }

    // --- CORREÇÃO DO PDF EM BRANCO ---
    private void gerarPdfComSeguranca() {
        if (osSelecionada == null) {
            mostrarAlerta("Atenção", "Selecione uma Ordem de Serviço!");
            return;
        }

        // 1. Busca os dados mais recentes do banco para evitar PDF incompleto
        // (O objeto na tabela pode estar desatualizado ou sem listas lazy)
        OrdemServico osCompleta = osService.buscarPorId(osSelecionada.getId());
        if (osCompleta == null) {
            mostrarAlerta("Erro", "Não foi possível carregar os dados completos da OS.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Salvar PDF");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Arquivos PDF", "*.pdf"));

        String nomeLimpo = "OS-" + osCompleta.getNumeroOS().replaceAll("[^a-zA-Z0-9.-]", "_") + ".pdf";
        fileChooser.setInitialFileName(nomeLimpo);

        File file = fileChooser.showSaveDialog(null);

        if (file != null) {
            // Feedback visual de carregamento
            btnImprimir.setText("Gerando...");
            btnImprimir.setDisable(true);

            // Roda em thread separada para não travar a UI se for pesado
            new Thread(() -> {
                try {
                    pdfService.gerarPdfOrdemServico(osCompleta, file);
                    Platform.runLater(() -> {
                        mostrarAlerta("Sucesso", "PDF gerado em:\n" + file.getAbsolutePath());
                        btnImprimir.setText("🖨 Imprimir PDF");
                        btnImprimir.setDisable(false);
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        mostrarAlerta("Erro", "Falha ao gerar PDF: " + ex.getMessage());
                        ex.printStackTrace();
                        btnImprimir.setText("🖨 Imprimir PDF");
                        btnImprimir.setDisable(false);
                    });
                }
            }).start();
        }
    }

    // --- Helpers Visuais ---

    private void configurarTextAreaAutoResize(TextArea textArea) {
        textArea.setWrapText(true);
        textArea.textProperty().addListener((obs, oldVal, newVal) -> {
            Text textNode = new Text(textArea.getText());
            textNode.setFont(textArea.getFont());
            double width = textArea.getWidth() - 20;
            if(width < 50) width = 300;
            textNode.setWrappingWidth(width);
            double height = textNode.getLayoutBounds().getHeight();
            textArea.setPrefHeight(Math.max(80, height + 20));
        });
    }

    private VBox criarCampo(String label, javafx.scene.Node campo) {
        Label l = new Label(label);
        l.getStyleClass().add("label-campo");
        return new VBox(2, l, campo);
    }

    private Button criarBotaoAcao(String texto, String corHex) {
        Button b = new Button(texto);
        configurarBotaoAnimado(b, corHex);
        b.setPrefWidth(110);
        return b;
    }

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

    private void carregarDadosFormulario(OrdemServico os) {
        lblTituloOS.setText(os.getNumeroOS() + " - " + os.getMaquina().getNumeroFrota());

        String textoStatus = os.getStatus().name();
        String cor = "#7f8c8d";
        if(os.getStatus() == StatusOrdem.AGUARDANDO_PECAS && os.getMotivoPausa() != null) {
            textoStatus = "AGUARD. " + os.getMotivoPausa();
            cor = "#8e44ad";
        } else if (os.getStatus() == StatusOrdem.ABERTA) cor = "#c0392b";
        else if (os.getStatus() == StatusOrdem.EM_ANDAMENTO) cor = "#f39c12";
        else if (os.getStatus() == StatusOrdem.CONCLUIDA) cor = "#27ae60";

        lblStatusBadge.setText(textoStatus);
        lblStatusBadge.setStyle("-fx-background-color: " + cor + "; -fx-text-fill: white; -fx-padding: 3 8 3 8; -fx-background-radius: 10; -fx-font-weight: bold;");

        dtAbertura.setValue(os.getDataAbertura().toLocalDate());
        txtHoraAbertura.setText(os.getDataAbertura().toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")));
        cbMaquina.setValue(os.getMaquina());
        cbLocal.setValue(os.getLocal());
        cbFrente.setValue(os.getFrenteTrabalho());
        cbTipoServico.setValue(os.getTipoAtendimento());
        cbPrioridade.setValue(os.getPrioridade());
        cbMecanico.setValue(os.getMecanicoResponsavel());

        if (os.getSolicitante() != null) {
            // Cria um objeto dummy para exibir o nome, já que o combo espera um Objeto Funcionario
            // Se sua lógica de converter exigir um objeto real, talvez precise buscar pelo nome no service
            Funcionario dummy = new Funcionario();
            dummy.setNome(os.getSolicitante());
            dummy.setMatricula("");
            cbSolicitante.setValue(dummy);
        } else {
            cbSolicitante.setValue(null);
        }

        cbTipoManutencao.setValue(os.getTipo());
        txtDescricao.setText(os.getDescricaoProblema());
        listaHistorico.getItems().setAll(os.getHistorico());
        if(!listaHistorico.getItems().isEmpty()) {
            listaHistorico.scrollTo(listaHistorico.getItems().size() - 1);
        }
    }

    private void configurarFiltragemTabela() {
        masterDataOS.setAll(osService.listarTodas());
        filteredDataOS = new FilteredList<>(masterDataOS, p -> true);

        txtPesquisa.textProperty().addListener((obs, old, novo) -> atualizarTabela());

        SortedList<OrdemServico> sorted = new SortedList<>(filteredDataOS);
        sorted.comparatorProperty().bind(tabela.comparatorProperty());
        tabela.setItems(sorted);

        atualizarTabela();
    }

    private void atualizarTabela() {
        filteredDataOS.setPredicate(os -> {
            String texto = txtPesquisa.getText() != null ? txtPesquisa.getText().toLowerCase() : "";
            boolean matchText = texto.isEmpty()
                    || os.getNumeroOS().toLowerCase().contains(texto)
                    || (os.getMaquina() != null && os.getMaquina().getNumeroFrota().toLowerCase().contains(texto));

            if(!matchText) return false;

            boolean isFinalizada = (os.getStatus() == StatusOrdem.CONCLUIDA || os.getStatus() == StatusOrdem.CANCELADA);
            if (!chkVerConcluidos.isSelected() && isFinalizada) return false;

            if (toggleFiltroStatus.getSelectedToggle() != null) {
                String filtro = toggleFiltroStatus.getSelectedToggle().getUserData().toString();
                if (filtro.equals("ABERTA") && os.getStatus() != StatusOrdem.ABERTA) return false;
                if (filtro.equals("EM_ANDAMENTO") && os.getStatus() != StatusOrdem.EM_ANDAMENTO) return false;
            }
            return true;
        });
    }

    // --- Ações de Lógica ---

    private void salvarEdicao() {
        try {
            LocalDate data = dtAbertura.getValue();
            LocalTime hora = LocalTime.parse(txtHoraAbertura.getText());
            osSelecionada.setDataAbertura(LocalDateTime.of(data, hora));
            osSelecionada.setMaquina(cbMaquina.getValue());
            osSelecionada.setLocal(cbLocal.getValue());
            osSelecionada.setFrenteTrabalho(cbFrente.getValue());
            osSelecionada.setMecanicoResponsavel(cbMecanico.getValue());
            osSelecionada.setTipoAtendimento(cbTipoServico.getValue());
            osSelecionada.setPrioridade(cbPrioridade.getValue());
            osSelecionada.setTipo(cbTipoManutencao.getValue());
            osSelecionada.setDescricaoProblema(txtDescricao.getText());
            if(cbSolicitante.getValue() != null) osSelecionada.setSolicitante(cbSolicitante.getValue().getNome());

            osService.atualizarDados(osSelecionada);

            mostrarAlerta("Sucesso", "Dados atualizados!");
            atualizarTabela();
            carregarDadosFormulario(osSelecionada);
        } catch (Exception ex) { mostrarAlerta("Erro", ex.getMessage()); }
    }

    private void acaoIniciar() {
        osService.mudarStatus(osSelecionada, StatusOrdem.EM_ANDAMENTO, "Início de atendimento");
        posAcao();
    }

    private void acaoPausar() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Aguardando");
        dialog.setHeaderText("Motivo da Pausa:");
        ButtonType btnOk = new ButtonType("Confirmar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnOk, ButtonType.CANCEL);

        ComboBox<TipoAtendimento> cbMotivo = new ComboBox<>();
        cbMotivo.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbMotivo, tipoService.listarTodos(), t -> t.getCodigo() + " - " + t.getDescricao());

        TextArea txtObsPausa = new TextArea();
        txtObsPausa.setPromptText("Detalhes adicionais (opcional)...");
        txtObsPausa.setPrefRowCount(3);

        VBox content = new VBox(10, new Label("Selecione o motivo (Tipo):"), cbMotivo, new Label("Observação da Pausa:"), txtObsPausa);
        dialog.getDialogPane().setContent(content);

        // Aplica Estilo ao Dialog
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == btnOk) {
            TipoAtendimento motivo = cbMotivo.getValue();
            if (motivo == null) { mostrarAlerta("Atenção", "Selecione um motivo!"); return; }
            String textoFinal = "Motivo: " + motivo.getDescricao();
            if (!txtObsPausa.getText().trim().isEmpty()) textoFinal += " - Obs: " + txtObsPausa.getText();
            osService.mudarStatus(osSelecionada, StatusOrdem.AGUARDANDO_PECAS, textoFinal);
            posAcao();
        }
    }

    private void acaoConcluir() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Concluir");
        dialog.setHeaderText("Finalizar Atendimento");
        ButtonType btnOk = new ButtonType("Finalizar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnOk, ButtonType.CANCEL);

        ComboBox<Funcionario> cbResp = new ComboBox<>();
        cbResp.setMaxWidth(Double.MAX_VALUE);
        configurarComboPesquisavel(cbResp, funcionarioService.listarTodos(), f -> f.getMatricula() + " - " + f.getNome());
        TextArea txtObs = new TextArea(); txtObs.setPrefRowCount(3);

        VBox content = new VBox(10, new Label("Responsável pela Baixa:"), cbResp, new Label("Observações Finais:"), txtObs);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == btnOk) {
            String resp = cbResp.getValue() != null ? cbResp.getValue().getNome() : "N/A";
            osService.mudarStatus(osSelecionada, StatusOrdem.CONCLUIDA, "Responsável: " + resp + ". Obs: " + txtObs.getText());
            posAcao();
        }
    }

    private void acaoExcluir() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Excluir");
        dialog.setHeaderText("ATENÇÃO: Exclusão de Ordem");
        dialog.setContentText("Motivo OBRIGATÓRIO:");
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

        dialog.showAndWait().ifPresent(motivo -> {
            if(motivo.trim().isEmpty()) { mostrarAlerta("Erro", "Motivo obrigatório!"); return; }
            osService.mudarStatus(osSelecionada, StatusOrdem.CANCELADA, "EXCLUÍDA: " + motivo);
            posAcao();
        });
    }

    private void posAcao() {
        masterDataOS.setAll(osService.listarTodas());
        atualizarTabela();
        // Recarrega o objeto para ter certeza do estado
        if (osSelecionada != null) {
            OrdemServico atualizada = osService.buscarPorId(osSelecionada.getId());
            if (atualizada != null) {
                mostrarDetalhes(atualizada);
            } else {
                mostrarVazio();
            }
        }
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

    private void mostrarAlerta(String titulo, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo); alert.setHeaderText(null); alert.setContentText(msg); alert.showAndWait();
    }
}