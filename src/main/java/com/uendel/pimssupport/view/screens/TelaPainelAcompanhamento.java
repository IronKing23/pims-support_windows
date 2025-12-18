package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.*;
import com.uendel.pimssupport.service.*;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.util.StringConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.prefs.Preferences;

@Component
public class TelaPainelAcompanhamento {

    @Autowired private OrdemServicoService osService;
    @Autowired private TipoAtendimentoService tipoService;
    @Autowired private FrenteTrabalhoService frenteService;
    @Autowired private PdfService pdfService;

    // Dados
    private ObservableList<OrdemServico> masterData = FXCollections.observableArrayList();
    private FilteredList<OrdemServico> filteredData;
    private SortedList<OrdemServico> sortedData;

    // Filtros UI
    private TextField txtBusca;
    private ComboBox<StatusOrdem> cbStatus;
    private ComboBox<Prioridade> cbPrioridade;
    private ComboBox<TipoAtendimento> cbTipo;
    private ComboBox<FrenteTrabalho> cbFrente;
    private CheckBox chkOcultarEncerradas;

    private TableView<OrdemServico> tabela;
    private Label lblResumo;

    private Timeline autoRefreshTimer;

    // --- CONFIGURAÇÃO DE FONTE (PERSISTENTE) ---
    private double tamanhoFonteAtual = 12.0; // Padrão
    private final Preferences prefs = Preferences.userNodeForPackage(TelaPainelAcompanhamento.class);

    // --- NAVEGAÇÃO: Callbacks ---
    private Consumer<Void> onIrParaNovaOS;
    private Consumer<OrdemServico> onIrParaGerenciarOS;

    public void setNavegacao(Consumer<Void> irParaNova, Consumer<OrdemServico> irParaGerenciar) {
        this.onIrParaNovaOS = irParaNova;
        this.onIrParaGerenciarOS = irParaGerenciar;
    }

    public VBox render() {
        // Carrega a preferência salva (ou usa 12.0 se não existir)
        tamanhoFonteAtual = prefs.getDouble("painel_font_size", 12.0);

        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.getStyleClass().add("painel-fundo");

        // --- 1. CABEÇALHO ---
        HBox header = new HBox(15);
        header.setPadding(new Insets(15, 20, 15, 20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("card");

        VBox titulos = new VBox(2);
        Label titulo = new Label("Painel de Controle Operacional");
        titulo.getStyleClass().add("titulo-grande");
        Label subtitulo = new Label("Monitoramento em tempo real (SLA 24h)");
        subtitulo.getStyleClass().add("texto-destaque");
        subtitulo.setStyle("-fx-font-size: 12px; -fx-opacity: 0.7;");
        titulos.getChildren().addAll(titulo, subtitulo);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        header.getChildren().addAll(titulos, spacer);

        // --- MENU DE AJUSTE VISUAL (FONTE) ---
        MenuButton btnAjusteVisual = new MenuButton("Aa");
        configurarBotaoMenu(btnAjusteVisual, "#8e44ad"); // Roxo

        // Slider de Fonte dentro do Menu
        Slider sliderFonte = new Slider(10, 20, tamanhoFonteAtual);
        sliderFonte.setShowTickLabels(true);
        sliderFonte.setShowTickMarks(true);
        sliderFonte.setMajorTickUnit(2);
        sliderFonte.setBlockIncrement(1);
        sliderFonte.setPrefWidth(150);

        Label lblValorFonte = new Label("Tamanho: " + (int)tamanhoFonteAtual);
        lblValorFonte.setStyle("-fx-font-size: 10px; -fx-text-fill: -color-fg-primary;");

        sliderFonte.valueProperty().addListener((obs, oldVal, newVal) -> {
            tamanhoFonteAtual = newVal.doubleValue();
            lblValorFonte.setText("Tamanho: " + (int)tamanhoFonteAtual);
            aplicarEstiloTabela(); // Atualiza em tempo real
            tabela.refresh(); // Força redesenho das linhas
            prefs.putDouble("painel_font_size", tamanhoFonteAtual); // Salva
        });

        VBox menuContent = new VBox(5, new Label("Ajuste de Leitura"), sliderFonte, lblValorFonte);
        menuContent.setPadding(new Insets(10));

        CustomMenuItem itemSlider = new CustomMenuItem(menuContent);
        itemSlider.setHideOnClick(false); // Mantém aberto enquanto arrasta
        btnAjusteVisual.getItems().add(itemSlider);

        header.getChildren().add(btnAjusteVisual);

        // --- SEGURANÇA ---
        Usuario usuario = AuthService.getUsuarioLogado();

        if (usuario != null && usuario.temAcesso("ABRIR_OS")) {
            Button btnNovaOS = new Button("➕ Nova OS");
            configurarBotaoProfundidade(btnNovaOS, "#27ae60");
            btnNovaOS.setOnAction(e -> {
                if (onIrParaNovaOS != null) onIrParaNovaOS.accept(null);
            });
            header.getChildren().add(btnNovaOS);
        }

        if (usuario != null && usuario.temAcesso("GERIR_OS")) {
            Button btnGerenciar = new Button("⚙️ Gerenciar");
            configurarBotaoProfundidade(btnGerenciar, "#2980b9");
            btnGerenciar.setOnAction(e -> {
                OrdemServico selecionada = tabela.getSelectionModel().getSelectedItem();
                if (onIrParaGerenciarOS != null) {
                    onIrParaGerenciarOS.accept(selecionada);
                }
            });
            header.getChildren().add(btnGerenciar);
        }

        Label lblRelogio = new Label("Auto-Refresh (30s)");
        lblRelogio.getStyleClass().add("texto-destaque");
        lblRelogio.setStyle("-fx-font-size: 10px; -fx-opacity: 0.6;");

        header.getChildren().addAll(new Separator(javafx.geometry.Orientation.VERTICAL), lblRelogio);

        // --- 2. FILTROS ---
        HBox filtros = criarBarraFiltros();

        // --- 3. TABELA ---
        tabela = criarTabela();
        tabela.setEffect(null);
        aplicarEstiloTabela(); // Aplica o tamanho da fonte inicial
        VBox.setVgrow(tabela, Priority.ALWAYS);

        // --- 4. RODAPÉ ---
        HBox footer = new HBox();
        footer.setPadding(new Insets(10));
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("footer-bar");

        lblResumo = new Label("Carregando dados...");
        lblResumo.getStyleClass().add("texto-destaque");
        footer.getChildren().add(lblResumo);

        layout.getChildren().addAll(header, filtros, tabela, footer);

        carregarDados();
        iniciarAutoRefresh();

        return layout;
    }

    private void aplicarEstiloTabela() {
        // Aplica o tamanho da fonte base na tabela.
        // As linhas herdam isso, mas precisamos garantir que as células personalizadas respeitem.
        tabela.setStyle("-fx-font-size: " + tamanhoFonteAtual + "px; -fx-background-color: transparent; -fx-table-cell-border-color: transparent;");
    }

    private void configuringMenuButton(MenuButton btn, String corHex) {
        btn.getStyleClass().add("button");
        btn.setStyle("-fx-background-color: " + corHex + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
    }

    // Helper para botões normais
    private void configurarBotaoProfundidade(Button btn, String corHex) {
        btn.getStyleClass().add("button");
        btn.setStyle("-fx-background-color: " + corHex + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        btn.setOnMouseEntered(e -> {
            btn.setScaleX(1.05); btn.setScaleY(1.05);
            btn.setEffect(new DropShadow(12, Color.rgb(0,0,0,0.2)));
        });
        btn.setOnMouseExited(e -> {
            btn.setScaleX(1.0); btn.setScaleY(1.0);
            btn.setEffect(null);
        });
    }

    // Helper para o MenuButton
    private void configurarBotaoMenu(MenuButton btn, String corHex) {
        btn.getStyleClass().add("button");
        btn.setStyle("-fx-background-color: " + corHex + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        btn.setOnMouseEntered(e -> {
            btn.setScaleX(1.05); btn.setScaleY(1.05);
            btn.setEffect(new DropShadow(12, Color.rgb(0,0,0,0.2)));
        });
        btn.setOnMouseExited(e -> {
            btn.setScaleX(1.0); btn.setScaleY(1.0);
            btn.setEffect(null);
        });
    }

    private HBox criarBarraFiltros() {
        HBox box = new HBox(12);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(15));
        box.getStyleClass().add("card");

        txtBusca = new TextField();
        txtBusca.setPromptText("🔍 Buscar Frota, OS, Local...");
        txtBusca.setPrefWidth(250);

        cbStatus = new ComboBox<>();
        cbStatus.setPromptText("Status");
        cbStatus.getItems().add(null);
        cbStatus.getItems().addAll(StatusOrdem.values());

        cbPrioridade = new ComboBox<>();
        cbPrioridade.setPromptText("Prio");
        cbPrioridade.getItems().add(null);
        cbPrioridade.getItems().addAll(Prioridade.values());

        cbTipo = new ComboBox<>();
        cbTipo.setPromptText("Tipo");
        configurarComboDin(cbTipo, tipoService.listarTodos(), t -> t.getDescricao());

        cbFrente = new ComboBox<>();
        cbFrente.setPromptText("Frente");
        configurarComboDin(cbFrente, frenteService.listarTodas(), f -> f.getNome());

        chkOcultarEncerradas = new CheckBox("Ocultar Encerradas");
        chkOcultarEncerradas.setSelected(true);
        chkOcultarEncerradas.getStyleClass().add("texto-destaque");

        Button btnLimpar = new Button("Limpar");
        btnLimpar.getStyleClass().add("button");
        btnLimpar.setOnAction(e -> limparFiltros());

        Button btnPdf = new Button("📄 PDF");
        configurarBotaoProfundidade(btnPdf, "#e67e22");
        btnPdf.setOnAction(e -> exportarRelatorio());

        txtBusca.textProperty().addListener(o -> aplicarFiltros());
        cbStatus.valueProperty().addListener(o -> aplicarFiltros());
        cbPrioridade.valueProperty().addListener(o -> aplicarFiltros());
        cbTipo.valueProperty().addListener(o -> aplicarFiltros());
        cbFrente.valueProperty().addListener(o -> aplicarFiltros());
        chkOcultarEncerradas.selectedProperty().addListener(o -> aplicarFiltros());

        box.getChildren().addAll(txtBusca, cbStatus, cbPrioridade, cbTipo, cbFrente,
                new Separator(javafx.geometry.Orientation.VERTICAL),
                chkOcultarEncerradas, btnLimpar, btnPdf);
        return box;
    }

    private TableView<OrdemServico> criarTabela() {
        TableView<OrdemServico> tb = new TableView<>();
        tb.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);

        // 1. Prioridade
        TableColumn<OrdemServico, Prioridade> colPrio = new TableColumn<>("Prio");
        colPrio.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getPrioridade()));
        colPrio.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Prioridade item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); setText("-"); }
                else {
                    Circle c = new Circle(5);
                    if(item == Prioridade.ALTA) c.setFill(Color.web("#e74c3c"));
                    else if(item == Prioridade.MEDIA) c.setFill(Color.web("#f39c12"));
                    else c.setFill(Color.web("#2ecc71"));
                    setGraphic(c);
                    setText(item.name());
                    setStyle("-fx-alignment: CENTER-LEFT;");
                }
            }
        });
        colPrio.setPrefWidth(90);

        // 2. Tempo (Com SLA Ícone) - FONT SIZE DINÂMICO
        TableColumn<OrdemServico, String> colTempo = new TableColumn<>("Tempo");
        colTempo.setCellValueFactory(d -> {
            if(d.getValue().getDataAbertura() == null) return new SimpleStringProperty("-");
            LocalDateTime fim = d.getValue().getDataFechamento() != null ? d.getValue().getDataFechamento() : LocalDateTime.now();
            long minutos = ChronoUnit.MINUTES.between(d.getValue().getDataAbertura(), fim);
            long dias = minutos / (24 * 60);
            long horas = (minutos / 60) % 24;
            return new SimpleStringProperty(dias + "d " + horas + "h");
        });

        colTempo.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setGraphic(null); setStyle(""); }
                else {
                    OrdemServico os = getTableView().getItems().get(getIndex());
                    long horasTotais = 0;
                    if (os.getDataAbertura() != null) {
                        horasTotais = ChronoUnit.HOURS.between(os.getDataAbertura(), LocalDateTime.now());
                    }

                    boolean slaEstourado = os.getPrioridade() == Prioridade.ALTA
                            && horasTotais >= 24
                            && os.getStatus() != StatusOrdem.CONCLUIDA
                            && os.getStatus() != StatusOrdem.CANCELADA;

                    if (slaEstourado) {
                        // Ícone visível + Texto vermelho
                        Label lblTexto = new Label(item.toUpperCase());
                        // Usa a variável tamanhoFonteAtual
                        lblTexto.setStyle("-fx-text-fill: red; -fx-font-weight: bold; -fx-font-size: " + tamanhoFonteAtual + "px;");

                        Label lblIcon = new Label("🔥");
                        // O ícone fica um pouco maior que o texto
                        lblIcon.setStyle("-fx-font-size: " + (tamanhoFonteAtual + 4) + "px; -fx-text-fill: #e74c3c;");

                        HBox box = new HBox(5, lblTexto, lblIcon);
                        box.setAlignment(Pos.CENTER);
                        setGraphic(box);
                        setText(null);
                    } else {
                        setText(item.toUpperCase());
                        setGraphic(null);
                        if (!item.startsWith("0d")) {
                            setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-alignment: CENTER;");
                        } else {
                            setStyle("-fx-alignment: CENTER;");
                        }
                    }
                }
            }
        });
        colTempo.setPrefWidth(110);

        // --- COLUNAS DE TEXTO ---
        TableColumn<OrdemServico, String> colData = createTextColumn("Abertura", d -> {
            String val = d.getValue().getDataAbertura() != null ? d.getValue().getDataAbertura().format(DateTimeFormatter.ofPattern("dd/MM HH:mm")) : "-";
            return new SimpleStringProperty(val);
        }, Pos.CENTER);

        TableColumn<OrdemServico, String> colNum = createTextColumn("Nº OS", d -> new SimpleStringProperty(safeUpper(d.getValue().getNumeroOS())), Pos.CENTER);
        colNum.setStyle("-fx-font-weight: bold; -fx-alignment: CENTER;");

        TableColumn<OrdemServico, String> colFrota = createTextColumn("Frota", d -> {
            String val = d.getValue().getMaquina() != null ? safeUpper(d.getValue().getMaquina().getNumeroFrota()) : "-";
            return new SimpleStringProperty(val);
        }, Pos.CENTER);
        colFrota.setStyle("-fx-font-weight: bold; -fx-alignment: CENTER;");

        TableColumn<OrdemServico, String> colModelo = createTextColumn("Modelo", d -> {
            String val = d.getValue().getMaquina() != null ? safeUpper(d.getValue().getMaquina().getDescricao()) : "-";
            return new SimpleStringProperty(val);
        }, Pos.CENTER_LEFT);

        TableColumn<OrdemServico, String> colLocal = createTextColumn("Local / Frente", d -> {
            String loc = d.getValue().getLocal() != null ? d.getValue().getLocal().getDescricao() : "S/ LOCAL";
            String fre = d.getValue().getFrenteTrabalho() != null ? d.getValue().getFrenteTrabalho().getNome() : "S/ FRENTE";
            return new SimpleStringProperty(safeUpper(loc + " (" + fre + ")"));
        }, Pos.CENTER_LEFT);

        TableColumn<OrdemServico, String> colGestor = createTextColumn("Gestor", d -> new SimpleStringProperty(safeUpper(d.getValue().getGestorNaEpoca())), Pos.CENTER_LEFT);

        // TIPO (BADGE)
        TableColumn<OrdemServico, OrdemServico> colTipo = new TableColumn<>("Tipo Serviço");
        colTipo.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colTipo.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(OrdemServico os, boolean empty) {
                super.updateItem(os, empty);
                if (empty || os == null) { setText(null); setStyle(""); }
                else {
                    String texto = os.getTipoAtendimento() != null ? safeUpper(os.getTipoAtendimento().getDescricao()) : "-";
                    String hexBgCor = "#555555";
                    if (os.getTipoAtendimento() != null && os.getTipoAtendimento().getCorHex() != null) {
                        hexBgCor = os.getTipoAtendimento().getCorHex();
                    }
                    String textColor = getContrastingTextColor(hexBgCor);
                    // Badge usa tamanho da fonte atual
                    String style = "-fx-font-weight: bold; -fx-alignment: CENTER; -fx-background-color: " + hexBgCor +
                            "; -fx-background-radius: 4; -fx-font-size: " + tamanhoFonteAtual + "px;";
                    if (textColor != null) style += " -fx-text-fill: " + textColor + ";";

                    setText(texto);
                    setStyle(style);
                }
            }
        });

        // Status
        TableColumn<OrdemServico, OrdemServico> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colStatus.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(OrdemServico os, boolean empty) {
                super.updateItem(os, empty);
                if (empty || os == null) { setGraphic(null); setText(null); }
                else {
                    String texto = os.getStatus() != null ? os.getStatus().name() : "N/A";
                    String corBg = "#95a5a6";
                    if(os.getStatus() == StatusOrdem.ABERTA) corBg = "#e74c3c";
                    else if(os.getStatus() == StatusOrdem.EM_ANDAMENTO) corBg = "#f39c12";
                    else if(os.getStatus() == StatusOrdem.AGUARDANDO_PECAS) {
                        corBg = "#8e44ad";
                        if(os.getMotivoPausa() != null) texto = "AGUARD. " + os.getMotivoPausa();
                    }
                    else if(os.getStatus() == StatusOrdem.CONCLUIDA) corBg = "#27ae60";

                    Label badge = new Label(safeUpper(texto));
                    // Badge do status também se ajusta, mas um pouco menor
                    badge.setStyle("-fx-background-color: " + corBg + "; -fx-text-fill: white; -fx-background-radius: 15; -fx-padding: 3 10 3 10; -fx-font-weight: bold; -fx-font-size: " + (tamanhoFonteAtual - 2) + "px;");
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                    setText(null);
                }
            }
        });
        colStatus.setPrefWidth(120);

        // Condição
        TableColumn<OrdemServico, String> colCond = createTextColumn("Condição", d -> {
            String val = d.getValue().getTipo() != null ? safeUpper(d.getValue().getTipo().getDescricao()) : "-";
            return new SimpleStringProperty(val);
        }, Pos.CENTER);

        // Descrição
        TableColumn<OrdemServico, String> colDesc = new TableColumn<>("Descrição");
        colDesc.setCellValueFactory(d -> new SimpleStringProperty(safeUpper(d.getValue().getDescricaoProblema())));
        colDesc.setPrefWidth(300);
        colDesc.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null); setGraphic(null); setTooltip(null);
                } else {
                    setText(item);
                    Tooltip tooltip = new Tooltip(item);
                    tooltip.setPrefWidth(400); tooltip.setWrapText(true);
                    setTooltip(tooltip);
                    setOnMouseClicked(event -> {
                        if (event.getClickCount() == 2) mostrarPopupDescricao(item);
                    });
                }
            }
        });

        tb.getColumns().addAll(colPrio, colTempo, colData, colNum, colFrota, colModelo, colLocal, colGestor, colTipo, colStatus, colCond, colDesc);

        // --- ROW FACTORY ---
        tb.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(OrdemServico item, boolean empty) {
                super.updateItem(item, empty);

                setStyle("");
                setEffect(null);

                if (item == null || empty) return;

                StringBuilder style = new StringBuilder();

                // 1. BARRA LATERAL COLORIDA
                if (item.getTipoAtendimento() != null && item.getTipoAtendimento().getCorHex() != null) {
                    String hexBg = item.getTipoAtendimento().getCorHex();
                    style.append("-fx-border-color: transparent transparent transparent ").append(hexBg).append("; -fx-border-width: 0 0 0 5;");
                }

                // 2. SLA ESTOURADO
                long horasTotais = 0;
                if(item.getDataAbertura() != null) {
                    horasTotais = ChronoUnit.HOURS.between(item.getDataAbertura(), LocalDateTime.now());
                }

                boolean slaEstourado = item.getPrioridade() == Prioridade.ALTA
                        && horasTotais >= 24
                        && item.getStatus() != StatusOrdem.CONCLUIDA
                        && item.getStatus() != StatusOrdem.CANCELADA;

                if (slaEstourado) {
                    setEffect(new DropShadow(15, Color.RED));
                    style.setLength(0);
                    style.append("-fx-border-color: red; -fx-border-width: 2;");
                }

                setStyle(style.toString());
            }
        });

        return tb;
    }

    private TableColumn<OrdemServico, String> createTextColumn(String title, Function<TableColumn.CellDataFeatures<OrdemServico, String>, ObservableValue<String>> mapper, Pos alignment) {
        TableColumn<OrdemServico, String> col = new TableColumn<>(title);
        col.setCellValueFactory(mapper::apply);
        col.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); }
                else {
                    setText(item);
                    setAlignment(alignment);
                }
            }
        });
        return col;
    }

    private void carregarDados() {
        List<OrdemServico> lista = osService.listarTodas();
        masterData.setAll(lista);
        filteredData = new FilteredList<>(masterData, p -> true);
        aplicarFiltros();
        sortedData = new SortedList<>(filteredData);
        sortedData.setComparator((os1, os2) -> {
            Prioridade p1 = os1.getPrioridade(); Prioridade p2 = os2.getPrioridade();
            if (p1 == null && p2 == null) return 0;
            if (p1 == null) return 1;
            if (p2 == null) return -1;
            return p1.compareTo(p2);
        });
        tabela.setItems(sortedData);
        atualizarResumo();
    }

    private void aplicarFiltros() {
        filteredData.setPredicate(os -> {
            if (chkOcultarEncerradas.isSelected()) {
                if (os.getStatus() == StatusOrdem.CONCLUIDA || os.getStatus() == StatusOrdem.CANCELADA) return false;
            }
            String texto = txtBusca.getText() != null ? txtBusca.getText().toLowerCase() : "";
            if (!texto.isEmpty()) {
                boolean match = (os.getNumeroOS() != null && os.getNumeroOS().toLowerCase().contains(texto)) ||
                        (os.getMaquina() != null && os.getMaquina().getNumeroFrota().toLowerCase().contains(texto)) ||
                        (os.getLocal() != null && os.getLocal().getDescricao().toLowerCase().contains(texto));
                if (!match) return false;
            }
            if (cbStatus.getValue() != null && os.getStatus() != cbStatus.getValue()) return false;
            if (cbPrioridade.getValue() != null && os.getPrioridade() != cbPrioridade.getValue()) return false;
            if (cbTipo.getValue() != null) {
                if (os.getTipoAtendimento() == null || !os.getTipoAtendimento().equals(cbTipo.getValue())) return false;
            }
            if (cbFrente.getValue() != null) {
                if (os.getFrenteTrabalho() == null || !os.getFrenteTrabalho().equals(cbFrente.getValue())) return false;
            }
            return true;
        });
        atualizarResumo();
    }

    private void atualizarResumo() {
        int total = filteredData.size();
        long altas = filteredData.stream().filter(os -> os.getPrioridade() == Prioridade.ALTA).count();
        long paradas = filteredData.stream().filter(os -> os.getTipo() == TipoManutencao.PARADA_OFICINA).count();
        lblResumo.setText(String.format("VISUALIZANDO: %d  |  PRIORIDADE ALTA: %d  |  MÁQUINAS PARADAS: %d", total, altas, paradas));
    }

    private void iniciarAutoRefresh() {
        if (autoRefreshTimer != null) autoRefreshTimer.stop();
        autoRefreshTimer = new Timeline(new KeyFrame(Duration.seconds(30), e -> {
            int index = tabela.getSelectionModel().getSelectedIndex();
            carregarDados();
            if(index >= 0 && index < tabela.getItems().size()) tabela.getSelectionModel().select(index);
        }));
        autoRefreshTimer.setCycleCount(Timeline.INDEFINITE);
        autoRefreshTimer.play();
    }

    private void limparFiltros() {
        txtBusca.clear(); cbStatus.setValue(null); cbPrioridade.setValue(null); cbTipo.setValue(null); cbFrente.setValue(null);
        chkOcultarEncerradas.setSelected(true);
    }

    private void mostrarPopupDescricao(String texto) {
        Stage popup = new Stage();
        popup.setTitle("Visualização Completa");

        TextArea area = new TextArea(texto);
        area.setWrapText(true);
        area.setEditable(false);
        area.setFont(Font.font("Segoe UI", 16));
        area.setPadding(new Insets(10));

        VBox layout = new VBox(area);
        layout.setPadding(new Insets(10));
        layout.setStyle("-fx-background-color: -color-bg-card;");

        VBox.setVgrow(area, Priority.ALWAYS);

        Scene scene = new Scene(layout, 500, 300);
        if (tabela.getScene() != null) {
            scene.getStylesheets().setAll(tabela.getScene().getStylesheets());
        }

        popup.setScene(scene);
        popup.centerOnScreen();
        popup.show();
    }

    private void exportarRelatorio() {
        List<OrdemServico> dadosVisiveis = sortedData.stream().toList();
        if (dadosVisiveis.isEmpty()) {
            mostrarAlerta("Atenção", "Não há dados na tabela para gerar o relatório.");
            return;
        }
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Salvar Relatório de Painel");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Arquivos PDF", "*.pdf"));
        fileChooser.setInitialFileName("Relatorio_Painel_" + java.time.LocalDate.now() + ".pdf");
        File file = fileChooser.showSaveDialog(null);
        if (file != null) {
            try {
                pdfService.gerarRelatorioPainel(dadosVisiveis, file);
                mostrarAlerta("Sucesso", "Relatório gerado em:\n" + file.getAbsolutePath());
            } catch (Exception ex) {
                mostrarAlerta("Erro", "Falha ao gerar relatório: " + ex.getMessage());
                ex.printStackTrace();
            }
        }
    }

    private <T> void configurarComboDin(ComboBox<T> cb, List<T> dados, Function<T, String> display) {
        cb.getItems().clear(); cb.getItems().add(null); cb.getItems().addAll(dados);
        cb.setConverter(new StringConverter<T>() {
            @Override public String toString(T obj) { return obj == null ? "TODOS" : display.apply(obj).toUpperCase(); }
            @Override public T fromString(String s) { return null; }
        });
    }

    private String safeUpper(String s) { return s != null ? s.toUpperCase() : ""; }

    private String getContrastingTextColor(String hexColor) {
        if (hexColor == null || !hexColor.startsWith("#") || hexColor.length() != 7) return null;
        try {
            int r = Integer.valueOf(hexColor.substring(1, 3), 16);
            int g = Integer.valueOf(hexColor.substring(3, 5), 16);
            int b = Integer.valueOf(hexColor.substring(5, 7), 16);
            double brightness = (r * 299 + g * 587 + b * 114) / 1000;
            return brightness > 128 ? "black" : "white";
        } catch (Exception e) { return null; }
    }

    private void mostrarAlerta(String titulo, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}