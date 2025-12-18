package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.OrdemServico;
import com.uendel.pimssupport.model.StatusOrdem;
import com.uendel.pimssupport.model.Usuario;
import com.uendel.pimssupport.service.AuthService;
import com.uendel.pimssupport.service.OrdemServicoService;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.util.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Component
public class TelaHome {

    @Autowired private OrdemServicoService osService;

    private Consumer<Void> onIrParaAbrirOS;
    private Consumer<Void> onIrParaGestaoOS;
    private Consumer<Void> onIrParaDashboard;
    private Consumer<Void> onIrParaPainel;

    private VBox rootLayout;
    private TextField txtBuscaGlobal;

    public void setNavegacao(Consumer<Void> navAbrir, Consumer<Void> navGestao, Consumer<Void> navDash, Consumer<Void> navPainel) {
        this.onIrParaAbrirOS = navAbrir;
        this.onIrParaGestaoOS = navGestao;
        this.onIrParaDashboard = navDash;
        this.onIrParaPainel = navPainel;
    }

    public Node render() {
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        // Garante fundo transparente no scroll para não conflitar com estilos
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-padding: 0;");

        rootLayout = new VBox(35);
        rootLayout.setPadding(new Insets(40, 60, 50, 60));
        rootLayout.getStyleClass().add("painel-fundo");
        rootLayout.setAlignment(Pos.TOP_CENTER);

        // --- CORREÇÃO DO ERRO DE TEXTURA ---
        // Desativa o cache de bitmap para evitar que o JavaFX tente criar
        // uma imagem maior que o limite da GPU (16384px).
        rootLayout.setCache(false);
        // Força a remoção de efeitos de sombra no container principal,
        // pois se o container crescer muito, a sombra quebra a renderização.
        rootLayout.setEffect(null);
        // -----------------------------------

        scrollPane.setContent(rootLayout);

        Usuario usuario = AuthService.getUsuarioLogado();
        if (usuario == null) return scrollPane;

        // 1. HEADER HERO
        rootLayout.getChildren().add(criarHeroHeader(usuario));

        // 2. BUSCA GLOBAL (SPOTLIGHT)
        if (usuario.temAcesso("GERIR_OS") || usuario.temAcesso("PAINEL") || usuario.temAcesso("ABRIR_OS")) {
            rootLayout.getChildren().add(criarBarraBusca());
        }

        // 3. ACESSO RÁPIDO (PRIMEIRO LUGAR)
        Label lblAcoes = new Label("Acesso Rápido");
        lblAcoes.setStyle("-fx-font-size: 18px; -fx-text-fill: -color-fg-secondary; -fx-font-weight: bold; -fx-opacity: 0.8;");

        FlowPane actionsGrid = new FlowPane();
        actionsGrid.setHgap(25); actionsGrid.setVgap(25);
        actionsGrid.setAlignment(Pos.CENTER);
        actionsGrid.setPadding(new Insets(10));
        // Evita que o FlowPane use cache se tiver muitos itens
        actionsGrid.setCache(false);

        if (usuario.temAcesso("ABRIR_OS")) actionsGrid.getChildren().add(criarActionTile("Abrir Nova OS", "Registrar solicitação", "📝", "#27ae60", e -> { if(onIrParaAbrirOS != null) onIrParaAbrirOS.accept(null); }));
        if (usuario.temAcesso("PAINEL")) actionsGrid.getChildren().add(criarActionTile("Painel Operacional", "Kanban em tempo real", "🔴", "#c0392b", e -> { if(onIrParaPainel != null) onIrParaPainel.accept(null); }));
        if (usuario.temAcesso("GERIR_OS")) actionsGrid.getChildren().add(criarActionTile("Gerenciar Ordens", "Editar e baixar OS", "⚙️", "#2980b9", e -> { if(onIrParaGestaoOS != null) onIrParaGestaoOS.accept(null); }));
        if (usuario.temAcesso("RELATORIOS")) actionsGrid.getChildren().add(criarActionTile("Indicadores (BI)", "Relatórios e métricas", "📊", "#8e44ad", e -> { if(onIrParaDashboard != null) onIrParaDashboard.accept(null); }));

        if (!actionsGrid.getChildren().isEmpty()) {
            VBox actionsContainer = new VBox(20, lblAcoes, actionsGrid);
            actionsContainer.setAlignment(Pos.CENTER);
            rootLayout.getChildren().addAll(actionsContainer);
        }

        // 4. DASHBOARD / KPI + GRÁFICOS (ABAIXO)
        if (usuario.temAcesso("DASH")) {
            rootLayout.getChildren().add(new Separator());

            // Trazendo dados com segurança (se houver milhões, pode demorar, mas não quebra a textura)
            List<OrdemServico> todas = osService.listarTodas();

            List<OrdemServico> emAtendimento = todas.stream()
                    .filter(os -> os.getStatus() == StatusOrdem.ABERTA || os.getStatus() == StatusOrdem.EM_ANDAMENTO)
                    .collect(Collectors.toList());
            List<OrdemServico> aguardando = todas.stream()
                    .filter(os -> os.getStatus() == StatusOrdem.AGUARDANDO_PECAS)
                    .collect(Collectors.toList());
            List<OrdemServico> concluidasHoje = todas.stream()
                    .filter(os -> os.getStatus() == StatusOrdem.CONCLUIDA &&
                            os.getDataFechamento() != null &&
                            os.getDataFechamento().toLocalDate().equals(LocalDate.now()))
                    .collect(Collectors.toList());
            List<OrdemServico> ativas = todas.stream()
                    .filter(os -> os.getStatus() != StatusOrdem.CONCLUIDA && os.getStatus() != StatusOrdem.CANCELADA)
                    .collect(Collectors.toList());

            HBox kpiContainer = new HBox(25);
            kpiContainer.setAlignment(Pos.CENTER);
            kpiContainer.getChildren().addAll(
                    criarCardKPI("EM ATENDIMENTO", emAtendimento.size(), "🔧", "#3498db", emAtendimento),
                    criarCardKPI("AGUARDANDO PEÇA", aguardando.size(), "⚠️", "#e67e22", aguardando),
                    criarCardKPI("CONCLUÍDAS HOJE", concluidasHoje.size(), "✅", "#27ae60", concluidasHoje),
                    criarCardKPI("TOTAL ATIVO", ativas.size(), "📋", "#7f8c8d", ativas)
            );
            rootLayout.getChildren().add(kpiContainer);

            if (!todas.isEmpty()) {
                HBox chartsContainer = criarSecaoGraficos(todas);
                rootLayout.getChildren().add(chartsContainer);
            }
        }

        animateEntrance(rootLayout);
        return scrollPane;
    }

    // --- MÉTODOS DE GRÁFICOS ---

    private HBox criarSecaoGraficos(List<OrdemServico> dados) {
        HBox box = new HBox(30);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(10));

        PieChart pieChart = criarGraficoPizzaTipos(dados);
        VBox cardPizza = envolverEmCard(pieChart, "Distribuição por Tipo");

        BarChart<String, Number> barChart = criarGraficoBarrasFrotas(dados);
        VBox cardBarras = envolverEmCard(barChart, "Top 5 Frotas (Ocorrências)");

        cardPizza.setPrefWidth(400);
        cardBarras.setPrefWidth(550);

        box.getChildren().addAll(cardPizza, cardBarras);
        return box;
    }

    private PieChart criarGraficoPizzaTipos(List<OrdemServico> dados) {
        Map<String, Long> contagem = dados.stream()
                .collect(Collectors.groupingBy(
                        os -> os.getTipoAtendimento() != null ? os.getTipoAtendimento().getDescricao() : "Não Classificado",
                        Collectors.counting()
                ));

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        contagem.forEach((tipo, qtd) -> pieData.add(new PieChart.Data(tipo, qtd)));

        PieChart chart = new PieChart(pieData);
        chart.setLabelsVisible(false);
        chart.setLegendSide(javafx.geometry.Side.RIGHT);
        chart.setPrefHeight(250);
        return chart;
    }

    private BarChart<String, Number> criarGraficoBarrasFrotas(List<OrdemServico> dados) {
        Map<String, Long> contagem = dados.stream()
                .filter(os -> os.getMaquina() != null)
                .collect(Collectors.groupingBy(
                        os -> os.getMaquina().getNumeroFrota(),
                        Collectors.counting()
                ));

        List<Map.Entry<String, Long>> top5 = contagem.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .limit(5)
                .collect(Collectors.toList());

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setTickUnit(1);

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);
        chart.setAnimated(true);
        chart.setPrefHeight(250);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<String, Long> entry : top5) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }

        chart.getData().add(series);
        return chart;
    }

    private VBox envolverEmCard(Node conteudo, String titulo) {
        VBox card = new VBox(10);
        card.getStyleClass().add("card");
        card.setStyle("-fx-background-color: -color-bg-card; -fx-background-radius: 12; -fx-padding: 15;");
        // Efeito no card individual é OK
        card.setEffect(new DropShadow(5, Color.rgb(0,0,0,0.1)));

        Label lblTitulo = new Label(titulo);
        lblTitulo.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: -color-fg-secondary;");

        card.getChildren().addAll(lblTitulo, conteudo);
        return card;
    }

    // --- MÉTODOS UI EXISTENTES ---

    private VBox criarHeroHeader(Usuario usuario) {
        VBox header = new VBox(8);
        header.setAlignment(Pos.CENTER);
        LocalDate hoje = LocalDate.now();
        String diaSemana = hoje.getDayOfWeek().getDisplayName(TextStyle.FULL, new Locale("pt", "BR"));
        String diaMes = hoje.format(DateTimeFormatter.ofPattern("dd 'de' MMMM"));
        String dataCompleta = diaSemana.substring(0, 1).toUpperCase() + diaSemana.substring(1) + ", " + diaMes;
        Label lblData = new Label(dataCompleta);
        lblData.setStyle("-fx-text-fill: -color-accent; -fx-font-size: 14px; -fx-font-weight: bold; -fx-opacity: 0.9;");
        String nome = (usuario != null) ? usuario.getNomeCompleto().split(" ")[0] : "Usuário";
        Label lblSaudacao = new Label(getSaudacaoTemporal() + ", " + nome + "!");
        lblSaudacao.setStyle("-fx-font-size: 36px; -fx-font-weight: bold; -fx-text-fill: -color-fg-primary;");
        Label lblSub = new Label("Bem-vindo ao PIMS Support. Selecione uma opção ou faça uma busca.");
        lblSub.setStyle("-fx-font-size: 16px; -fx-text-fill: -color-fg-secondary; -fx-opacity: 0.7;");
        header.getChildren().addAll(lblData, lblSaudacao, lblSub);
        return header;
    }

    private HBox criarBarraBusca() {
        HBox box = new HBox(10);
        box.setAlignment(Pos.CENTER);
        box.setMaxWidth(600);
        box.setPadding(new Insets(8));
        String styleNormal = "-fx-background-color: -color-bg-card; -fx-background-radius: 30; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 10, 0, 0, 2);";
        String styleFocado = "-fx-background-color: -color-bg-card; -fx-background-radius: 30; -fx-effect: dropshadow(three-pass-box, rgba(41, 128, 185, 0.4), 15, 0, 0, 2);";
        box.setStyle(styleNormal);
        txtBuscaGlobal = new TextField();
        txtBuscaGlobal.setPromptText("🔍 Buscar OS ou Frota...");
        txtBuscaGlobal.setStyle("-fx-background-color: transparent; -fx-text-fill: -color-fg-primary; -fx-font-size: 14px;");
        txtBuscaGlobal.setPrefWidth(450);
        txtBuscaGlobal.focusedProperty().addListener((obs, old, novo) -> box.setStyle(novo ? styleFocado : styleNormal));
        Button btnBuscar = new Button("BUSCAR");
        btnBuscar.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-background-radius: 20; -fx-font-weight: bold; -fx-cursor: hand; -fx-font-size: 12px;");
        btnBuscar.setPadding(new Insets(8, 20, 8, 20));
        Runnable acaoBusca = () -> realizarBuscaGlobal(txtBuscaGlobal.getText());
        btnBuscar.setOnAction(e -> acaoBusca.run());
        txtBuscaGlobal.setOnKeyPressed(e -> { if(e.getCode() == KeyCode.ENTER) acaoBusca.run(); });
        box.getChildren().addAll(txtBuscaGlobal, btnBuscar);
        return box;
    }

    private void realizarBuscaGlobal(String termo) {
        if (termo == null || termo.trim().isEmpty()) return;
        String termoLimpo = termo.trim().toLowerCase();
        List<OrdemServico> todas = osService.listarTodas();
        List<OrdemServico> resultados = todas.stream()
                .filter(os -> os.getNumeroOS().toLowerCase().contains(termoLimpo) ||
                        os.getMaquina().getNumeroFrota().toLowerCase().contains(termoLimpo))
                .collect(Collectors.toList());
        if (resultados.isEmpty()) mostrarAlertaFlutuante("Nenhum registro encontrado para: " + termo);
        else if (resultados.size() == 1) mostrarPopupDetalhes("Resultado da Busca", resultados, "#2980b9");
        else mostrarPopupDetalhes("Resultados para '" + termo + "'", resultados, "#2980b9");
        txtBuscaGlobal.clear();
    }

    private void mostrarAlertaFlutuante(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Busca Global");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.initOwner(rootLayout.getScene().getWindow());
        alert.show();
    }

    private Node criarCardKPI(String titulo, int valor, String emoji, String corDestaque, List<OrdemServico> dados) {
        VBox card = new VBox(10);
        card.setPrefSize(220, 130);
        card.getStyleClass().add("card");
        card.setStyle("-fx-background-color: -color-bg-card; -fx-background-radius: 12; -fx-border-radius: 12; -fx-border-color: " + corDestaque + "; -fx-border-width: 0 0 0 6;");
        card.setPadding(new Insets(20));
        card.setAlignment(Pos.CENTER_LEFT);
        card.setEffect(new DropShadow(10, Color.rgb(0,0,0,0.1)));
        HBox topRow = new HBox(15);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label lblEmoji = new Label(emoji); lblEmoji.setStyle("-fx-font-size: 24px;");
        Label lblValor = new Label(String.valueOf(valor)); lblValor.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: -color-fg-primary;");
        topRow.getChildren().addAll(lblEmoji, lblValor);
        Label lblTitulo = new Label(titulo); lblTitulo.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: -color-fg-secondary; -fx-letter-spacing: 1px;");
        card.getChildren().addAll(topRow, lblTitulo);
        configurarHover(card);
        if(!dados.isEmpty()) {
            card.setCursor(Cursor.HAND);
            card.setOnMouseClicked(e -> mostrarPopupDetalhes(titulo, dados, corDestaque));
            Tooltip t = new Tooltip("Clique para ver detalhes");
            Tooltip.install(card, t);
        }
        return card;
    }

    private Node criarActionTile(String titulo, String subtitulo, String emoji, String cor, javafx.event.EventHandler<javafx.event.ActionEvent> acao) {
        Button btnInvisible = new Button(); btnInvisible.setVisible(false); btnInvisible.setOnAction(acao);
        VBox tile = new VBox(10);
        tile.setPrefSize(200, 160);
        tile.getStyleClass().add("card");
        tile.setStyle("-fx-background-color: -color-bg-card; -fx-background-radius: 15; -fx-border-radius: 15;");
        tile.setPadding(new Insets(20));
        tile.setAlignment(Pos.CENTER);
        tile.setEffect(new DropShadow(8, Color.rgb(0,0,0,0.08)));
        tile.setCursor(Cursor.HAND);
        StackPane iconContainer = new StackPane();
        Circle bgCircle = new Circle(30, Color.web(cor, 0.15));
        Label lblIcon = new Label(emoji); lblIcon.setStyle("-fx-font-size: 28px;");
        iconContainer.getChildren().addAll(bgCircle, lblIcon);
        Label lblTitulo = new Label(titulo); lblTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: -color-fg-primary;");
        Label lblSub = new Label(subtitulo); lblSub.setStyle("-fx-font-size: 11px; -fx-text-fill: -color-fg-secondary; -fx-opacity: 0.8;");
        lblSub.setWrapText(true); lblSub.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        tile.getChildren().addAll(iconContainer, lblTitulo, lblSub);
        tile.setOnMouseClicked(e -> acao.handle(null));
        tile.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(200), tile); st.setToX(1.05); st.setToY(1.05); st.play();
            tile.setEffect(new DropShadow(20, Color.web(cor, 0.4)));
            tile.setStyle("-fx-background-color: -color-bg-card; -fx-background-radius: 15; -fx-border-color: " + cor + "; -fx-border-width: 2; -fx-border-radius: 15;");
        });
        tile.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(200), tile); st.setToX(1.0); st.setToY(1.0); st.play();
            tile.setEffect(new DropShadow(8, Color.rgb(0,0,0,0.08)));
            tile.setStyle("-fx-background-color: -color-bg-card; -fx-background-radius: 15;");
        });
        return tile;
    }

    private void mostrarPopupDetalhes(String titulo, List<OrdemServico> dados, String corHeader) {
        if (dados.isEmpty()) return;
        Dialog<Void> dialog = new Dialog<>();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Detalhes");
        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.getStyleClass().add("painel-fundo");
        if (rootLayout.getScene() != null) dialogPane.getStylesheets().setAll(rootLayout.getScene().getStylesheets());
        VBox headerBox = new VBox(5); headerBox.setPadding(new Insets(20)); headerBox.setStyle("-fx-background-color: " + corHeader + ";");
        Label lblTit = new Label(titulo); lblTit.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label lblCount = new Label(dados.size() + " registros"); lblCount.setStyle("-fx-text-fill: white; -fx-opacity: 0.9;");
        headerBox.getChildren().addAll(lblTit, lblCount);
        TableView<OrdemServico> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<OrdemServico, String> cOS = new TableColumn<>("OS"); cOS.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNumeroOS()));
        TableColumn<OrdemServico, String> cFrota = new TableColumn<>("Frota"); cFrota.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMaquina().getNumeroFrota()));
        TableColumn<OrdemServico, String> cDesc = new TableColumn<>("Descrição"); cDesc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDescricaoProblema()));
        table.getColumns().addAll(cOS, cFrota, cDesc);
        table.getItems().addAll(dados);
        table.setPrefSize(600, 350);
        VBox content = new VBox(headerBox, table);
        dialogPane.setContent(content); dialogPane.setPadding(Insets.EMPTY);
        dialogPane.getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private void configurarHover(Node node) {
        node.setOnMouseEntered(e -> { node.setScaleX(1.02); node.setScaleY(1.02); });
        node.setOnMouseExited(e -> { node.setScaleX(1.0); node.setScaleY(1.0); });
    }

    private void animateEntrance(Node node) {
        FadeTransition ft = new FadeTransition(Duration.millis(800), node); ft.setFromValue(0); ft.setToValue(1); ft.play();
    }

    private String getSaudacaoTemporal() {
        int hora = LocalTime.now().getHour();
        if (hora >= 5 && hora < 12) return "Bom dia";
        if (hora >= 12 && hora < 18) return "Boa tarde";
        return "Boa noite";
    }
}