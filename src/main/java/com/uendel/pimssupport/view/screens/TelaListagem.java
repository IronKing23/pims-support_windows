package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.Maquina;
import com.uendel.pimssupport.model.OrdemServico;
import com.uendel.pimssupport.model.StatusOrdem;
import com.uendel.pimssupport.service.FrenteTrabalhoService;
import com.uendel.pimssupport.service.MaquinaService;
import com.uendel.pimssupport.service.OrdemServicoService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class TelaListagem {

    @Autowired private MaquinaService maquinaService;
    @Autowired private OrdemServicoService osService;
    @Autowired private FrenteTrabalhoService frenteService;

    // UI Components
    private ListView<Maquina> listaResultados;
    private TextField txtBuscaFrota;
    private ComboBox<String> cbGestor;
    private ComboBox<String> cbFrente;

    private ScrollPane scrollConteudo;
    private VBox conteudoDashboard;

    public VBox render() {
        VBox layout = new VBox(0);
        layout.getStyleClass().add("painel-fundo");

        // 1. Cabeçalho
        HBox header = new HBox(20);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(15));
        header.getStyleClass().add("card");

        Label titulo = new Label("Inteligência de Frota & BI");
        titulo.getStyleClass().add("titulo-grande");

        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        // Botão para voltar à visão global
        Button btnVisaoGlobal = new Button("📊 Visão Global da Safra");
        btnVisaoGlobal.setStyle("-fx-cursor: hand; -fx-background-color: -color-accent; -fx-text-fill: white; -fx-font-weight: bold;");
        btnVisaoGlobal.setOnAction(e -> carregarDashboardGlobal());

        header.getChildren().addAll(titulo, spacer, btnVisaoGlobal);

        // 2. Split Pane
        SplitPane split = new SplitPane();
        split.setStyle("-fx-background-color: transparent; -fx-padding: 10;");

        VBox painelBusca = criarPainelBuscaLateral();

        scrollConteudo = new ScrollPane();
        scrollConteudo.setFitToWidth(true);
        scrollConteudo.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        conteudoDashboard = new VBox(20);
        conteudoDashboard.setPadding(new Insets(20));
        scrollConteudo.setContent(conteudoDashboard);

        split.getItems().addAll(painelBusca, scrollConteudo);
        split.setDividerPositions(0.22); // Barra lateral menor

        VBox.setVgrow(split, Priority.ALWAYS);
        layout.getChildren().addAll(header, split);

        // Inicia com a Visão Global (Analytics)
        carregarDashboardGlobal();

        return layout;
    }

    private VBox criarPainelBuscaLateral() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(15));
        box.getStyleClass().add("card");

        Label lblFiltros = new Label("Filtros de Busca");
        lblFiltros.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 0.8;");

        txtBuscaFrota = new TextField();
        txtBuscaFrota.setPromptText("Frota ou Modelo...");

        cbGestor = new ComboBox<>();
        cbGestor.setPromptText("Selecione Gestor");
        cbGestor.setMaxWidth(Double.MAX_VALUE);
        // Popula gestores
        List<String> gestores = maquinaService.listarTodas().stream()
                .map(Maquina::getGestorResponsavel)
                .filter(Objects::nonNull).distinct().sorted().collect(Collectors.toList());
        cbGestor.getItems().add("Todos");
        cbGestor.getItems().addAll(gestores);

        cbFrente = new ComboBox<>();
        cbFrente.setPromptText("Frente de Trabalho");
        cbFrente.setMaxWidth(Double.MAX_VALUE);
        cbFrente.getItems().add("Todas");
        frenteService.listarTodas().forEach(f -> cbFrente.getItems().add(f.getNome()));

        Button btnBuscar = new Button("🔍 Buscar");
        btnBuscar.setMaxWidth(Double.MAX_VALUE);
        btnBuscar.setStyle("-fx-background-color: -color-accent; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        btnBuscar.setOnAction(e -> executarBusca());

        Separator sep = new Separator();

        listaResultados = new ListView<>();
        listaResultados.setPlaceholder(new Label("Utilize os filtros para buscar"));
        listaResultados.setStyle("-fx-background-color: transparent; -fx-background-insets: 0;");
        VBox.setVgrow(listaResultados, Priority.ALWAYS);

        listaResultados.setCellFactory(param -> new ListCell<>() {
            @Override protected void updateItem(Maquina m, boolean empty) {
                super.updateItem(m, empty);
                if (empty || m == null) {
                    setText(null); setGraphic(null);
                    setStyle("-fx-background-color: transparent;");
                } else {
                    HBox cell = new HBox(10);
                    cell.setAlignment(Pos.CENTER_LEFT);

                    Circle status = new Circle(4);
                    // Lógica simples: Se tem cor definida, usa. Senão cinza.
                    status.setFill(Color.web(m.getStatusCor() != null ? m.getStatusCor() : "#bdc3c7"));

                    VBox info = new VBox(2);
                    Label l1 = new Label(m.getNumeroFrota());
                    l1.setStyle("-fx-font-weight: bold;"); // Cor vem do CSS
                    Label l2 = new Label(m.getDescricao());
                    l2.setStyle("-fx-font-size: 10px; -fx-opacity: 0.7;");

                    info.getChildren().addAll(l1, l2);
                    cell.getChildren().addAll(status, info);
                    setGraphic(cell);
                    setStyle("-fx-background-color: transparent; -fx-border-color: -color-border; -fx-border-width: 0 0 1 0;");
                }
            }
        });

        listaResultados.getSelectionModel().selectedItemProperty().addListener((obs, old, novo) -> {
            if (novo != null) carregarDashboardIndividual(novo);
        });

        box.getChildren().addAll(lblFiltros, txtBuscaFrota, cbGestor, cbFrente, btnBuscar, sep, listaResultados);
        return box;
    }

    // --- LÓGICA DE BUSCA ---
    private void executarBusca() {
        String texto = txtBuscaFrota.getText().toLowerCase();
        String gestor = cbGestor.getValue();
        String frente = cbFrente.getValue();

        List<Maquina> resultado = maquinaService.listarTodas().stream().filter(m -> {
            boolean matchTexto = texto.isEmpty() || m.getNumeroFrota().toLowerCase().contains(texto) || m.getDescricao().toLowerCase().contains(texto);
            boolean matchGestor = gestor == null || gestor.equals("Todos") || (m.getGestorResponsavel() != null && m.getGestorResponsavel().equals(gestor));
            boolean matchFrente = frente == null || frente.equals("Todas") || (m.getFrenteTrabalho() != null && m.getFrenteTrabalho().equals(frente));

            return matchTexto && matchGestor && matchFrente;
        }).collect(Collectors.toList());

        listaResultados.setItems(FXCollections.observableArrayList(resultado));
        if (resultado.isEmpty()) {
            listaResultados.setPlaceholder(new Label("Nenhum resultado encontrado"));
        }
    }

    // =================================================================================
    // MODO 1: DASHBOARD GLOBAL (Quando abre a tela ou clica no botão voltar)
    // =================================================================================
    private void carregarDashboardGlobal() {
        conteudoDashboard.getChildren().clear();
        listaResultados.getSelectionModel().clearSelection();

        Label lblTitulo = new Label("Visão Geral da Operação (Global)");
        lblTitulo.getStyleClass().add("titulo-grande");

        List<OrdemServico> todasOS = osService.listarTodas();

        // 1. Gráficos Lado a Lado
        HBox boxGraficos = new HBox(20);

        // Gráfico 1: Top 5 Máquinas com mais problemas
        BarChart<String, Number> chartMaquinas = criarGraficoTopMaquinas(todasOS);
        VBox card1 = envolverEmCard("Ranking: Máquinas com mais Ordens", chartMaquinas);
        HBox.setHgrow(card1, Priority.ALWAYS);

        // Gráfico 2: Locais com mais chamados
        BarChart<String, Number> chartLocais = criarGraficoTopLocais(todasOS);
        VBox card2 = envolverEmCard("Ranking: Locais com mais Chamados", chartLocais);
        HBox.setHgrow(card2, Priority.ALWAYS);

        boxGraficos.getChildren().addAll(card1, card2);

        // 2. Gráfico 3: Tipos de Problema (Pizza)
        PieChart chartTipos = criarGraficoPizzaTipos(todasOS);
        VBox card3 = envolverEmCard("Distribuição por Tipo de Serviço", chartTipos);

        // 3. Tabela: Ranking de Mecânicos (Eficiência/Volume)
        VBox cardMecanicos = criarRankingMecanicos(todasOS);

        conteudoDashboard.getChildren().addAll(lblTitulo, boxGraficos, card3, cardMecanicos);
    }

    // =================================================================================
    // MODO 2: DASHBOARD INDIVIDUAL (Quando seleciona uma máquina)
    // =================================================================================
    private void carregarDashboardIndividual(Maquina maquina) {
        conteudoDashboard.getChildren().clear();

        // Header da Máquina
        HBox headerMaq = new HBox(15);
        headerMaq.setAlignment(Pos.CENTER_LEFT);
        Label lblFrota = new Label(maquina.getNumeroFrota());
        lblFrota.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: -color-accent;");
        Label lblDesc = new Label(maquina.getDescricao());
        lblDesc.setStyle("-fx-font-size: 16px; -fx-opacity: 0.7; -fx-padding: 10 0 0 0;");
        headerMaq.getChildren().addAll(lblFrota, lblDesc);

        // Dados
        List<OrdemServico> historico = osService.listarTodas().stream()
                .filter(os -> os.getMaquina().getId().equals(maquina.getId()))
                .collect(Collectors.toList());

        // KPIs
        HBox kpis = new HBox(15);
        long totalHorasParadas = calcularHorasParadas(historico);
        kpis.getChildren().add(criarKpiCard("Total Ordens", String.valueOf(historico.size())));
        kpis.getChildren().add(criarKpiCard("Horas Paradas (Est.)", totalHorasParadas + "h"));

        long pendencias = historico.stream().filter(os -> os.getStatus() != StatusOrdem.CONCLUIDA && os.getStatus() != StatusOrdem.CANCELADA).count();
        kpis.getChildren().add(criarKpiCard("Pendências Ativas", String.valueOf(pendencias)));

        // Tabela Histórico Recente
        TableView<OrdemServico> tabelaHist = criarTabelaHistorico(historico);
        VBox cardTabela = envolverEmCard("Histórico Recente de Manutenção", tabelaHist);

        conteudoDashboard.getChildren().addAll(headerMaq, new Separator(), kpis, cardTabela);
    }

    // --- GERADORES DE GRÁFICOS ---

    private BarChart<String, Number> criarGraficoTopMaquinas(List<OrdemServico> dados) {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);

        // Agrupa por frota e conta
        Map<String, Long> contagem = dados.stream()
                .collect(Collectors.groupingBy(os -> os.getMaquina().getNumeroFrota(), Collectors.counting()));

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        contagem.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue())) // Decrescente
                .limit(5) // Top 5
                .forEach(e -> series.getData().add(new XYChart.Data<>(e.getKey(), e.getValue())));

        chart.getData().add(series);
        chart.setPrefHeight(250);
        return chart;
    }

    private BarChart<String, Number> criarGraficoTopLocais(List<OrdemServico> dados) {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);

        Map<String, Long> contagem = dados.stream()
                .filter(os -> os.getLocal() != null)
                .collect(Collectors.groupingBy(os -> os.getLocal().getDescricao(), Collectors.counting()));

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        contagem.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .limit(5)
                .forEach(e -> series.getData().add(new XYChart.Data<>(e.getKey(), e.getValue())));

        chart.getData().add(series);
        chart.setPrefHeight(250);
        return chart;
    }

    private PieChart criarGraficoPizzaTipos(List<OrdemServico> dados) {
        Map<String, Long> contagem = dados.stream()
                .filter(os -> os.getTipoAtendimento() != null)
                .collect(Collectors.groupingBy(os -> os.getTipoAtendimento().getDescricao(), Collectors.counting()));

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        contagem.forEach((k, v) -> pieData.add(new PieChart.Data(k, v)));

        PieChart chart = new PieChart(pieData);
        chart.setPrefHeight(300);
        chart.setLabelsVisible(true);
        chart.setLegendSide(Side.RIGHT);
        return chart;
    }

    private VBox criarRankingMecanicos(List<OrdemServico> dados) {
        VBox box = new VBox(10);

        TableView<Map.Entry<String, Long>> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-background-color: transparent;");

        TableColumn<Map.Entry<String, Long>, String> colNome = new TableColumn<>("Mecânico");
        colNome.setCellValueFactory(p -> new javafx.beans.property.SimpleStringProperty(p.getValue().getKey()));

        TableColumn<Map.Entry<String, Long>, Number> colQtd = new TableColumn<>("Chamados Atendidos");
        colQtd.setCellValueFactory(p -> new javafx.beans.property.SimpleLongProperty(p.getValue().getValue()));

        table.getColumns().addAll(colNome, colQtd);

        Map<String, Long> ranking = dados.stream()
                .filter(os -> os.getMecanicoResponsavel() != null)
                .collect(Collectors.groupingBy(os -> os.getMecanicoResponsavel().getNome(), Collectors.counting()));

        List<Map.Entry<String, Long>> listaRanking = new ArrayList<>(ranking.entrySet());
        listaRanking.sort((e1, e2) -> e2.getValue().compareTo(e1.getValue())); // Decrescente

        table.setItems(FXCollections.observableArrayList(listaRanking.stream().limit(10).collect(Collectors.toList())));
        table.setPrefHeight(300);

        return envolverEmCard("🏆 Ranking de Produtividade (Mecânicos)", table);
    }

    // --- TABELA HISTÓRICO INDIVIDUAL ---
    private TableView<OrdemServico> criarTabelaHistorico(List<OrdemServico> dados) {
        TableView<OrdemServico> tb = new TableView<>();
        tb.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tb.setPrefHeight(200);

        // Ordena por data (mais recente primeiro)
        dados.sort((o1, o2) -> o2.getDataAbertura().compareTo(o1.getDataAbertura()));

        TableColumn<OrdemServico, String> colData = new TableColumn<>("Data");
        colData.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getDataAbertura().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))));

        TableColumn<OrdemServico, String> colTipo = new TableColumn<>("Serviço");
        colTipo.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getTipoAtendimento() != null ? d.getValue().getTipoAtendimento().getDescricao() : "-"));

        TableColumn<OrdemServico, String> colDesc = new TableColumn<>("Problema");
        colDesc.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getDescricaoProblema()));

        TableColumn<OrdemServico, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getStatus().name()));

        tb.getColumns().addAll(colData, colTipo, colDesc, colStatus);
        tb.setItems(FXCollections.observableArrayList(dados));
        return tb;
    }

    // --- UTILITÁRIOS ---

    private VBox envolverEmCard(String titulo, javafx.scene.Node conteudo) {
        VBox card = new VBox(10);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(15));

        Label lbl = new Label(titulo);
        lbl.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-opacity: 0.8;");

        card.getChildren().addAll(lbl, conteudo);
        return card;
    }

    private VBox criarKpiCard(String titulo, String valor) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(15));
        card.setPrefWidth(180);
        card.getStyleClass().add("card");
        card.setStyle("-fx-border-color: -color-border -color-border -color-accent -color-border; -fx-border-width: 0 0 4 0;");

        Label lVal = new Label(valor);
        lVal.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        Label lTit = new Label(titulo.toUpperCase());
        lTit.setStyle("-fx-font-size: 10px; -fx-opacity: 0.6; -fx-font-weight: bold;");

        card.getChildren().addAll(lVal, lTit);
        return card;
    }

    private long calcularHorasParadas(List<OrdemServico> lista) {
        long minutosTotais = 0;
        for (OrdemServico os : lista) {
            // Calcula apenas se a OS já foi concluída, senão conta até agora
            LocalDateTime fim = os.getDataFechamento() != null ? os.getDataFechamento() : LocalDateTime.now();
            // Só conta se foi "PARADA_OFICINA" (Assumindo que temos esse tipo no Enum ou lógica similar)
            // Aqui vamos somar tudo para simplificar, mas você pode filtrar pelo os.getTipo()
            minutosTotais += Duration.between(os.getDataAbertura(), fim).toMinutes();
        }
        return minutosTotais / 60;
    }
}