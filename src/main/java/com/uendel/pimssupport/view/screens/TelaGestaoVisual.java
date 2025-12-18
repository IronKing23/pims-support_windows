package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.*;
import com.uendel.pimssupport.service.*;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;
import javafx.util.Callback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class TelaGestaoVisual {

    @Autowired private MaquinaService maquinaService;
    @Autowired private FrenteTrabalhoService frenteService;

    // --- ESTADOS DOS FILTROS ---
    private String textoBusca = "";
    private String gestorSelecionado = "Todos";
    private Set<String> frentesVisiveis = new HashSet<>();
    private boolean isPrimeiroCarregamento = true;

    // Referências de UI
    private BorderPane rootLayout;
    private ListView<Maquina> listaBacklog;
    private HBox containerFrentes;
    private MenuButton menuColunas;

    public BorderPane render(BorderPane root) {
        this.rootLayout = root;

        if (isPrimeiroCarregamento) {
            carregarTodasFrentesNoFiltro();
            isPrimeiroCarregamento = false;
        }

        BorderPane layoutPrincipal = new BorderPane();
        // TEMA: Usa classe do CSS em vez de cor fixa
        layoutPrincipal.getStyleClass().add("painel-fundo");

        // 1. BARRA DE FILTROS
        layoutPrincipal.setTop(criarBarraFerramentas());

        // 2. BACKLOG (Esquerda)
        VBox painelBacklog = criarPainelBacklog();

        // 3. FRENTES DE TRABALHO
        ScrollPane scrollFrentes = new ScrollPane();
        containerFrentes = new HBox(15);
        containerFrentes.setPadding(new Insets(10));
        containerFrentes.setAlignment(Pos.TOP_LEFT);

        scrollFrentes.setContent(containerFrentes);
        scrollFrentes.setFitToHeight(true);
        // Garante transparência para pegar o fundo do tema
        scrollFrentes.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        SplitPane split = new SplitPane();
        split.getItems().addAll(painelBacklog, scrollFrentes);
        split.setDividerPositions(0.25);

        layoutPrincipal.setCenter(split);

        // 4. CARREGAR DADOS
        atualizarTodasColunas();

        return layoutPrincipal;
    }

    private void carregarTodasFrentesNoFiltro() {
        frentesVisiveis.clear();
        frentesVisiveis.add("Sem Frente");
        frenteService.listarTodas().forEach(f -> frentesVisiveis.add(f.getNome()));
    }

    // --- PAINEL DE BACKLOG ---
    private VBox criarPainelBacklog() {
        VBox box = new VBox(5);
        box.setPadding(new Insets(10));
        // TEMA: Usa 'card' para o fundo, mas mantém a borda direita específica
        box.getStyleClass().add("card");
        // Sobrescreve apenas a borda para ser só na direita
        box.setStyle("-fx-border-color: -color-border; -fx-border-width: 0 1 0 0;");

        Label lblTitulo = new Label("📦 Backlog / Pátio");
        // TEMA: Remove cor fixa, usa classe de destaque
        lblTitulo.getStyleClass().add("texto-destaque");
        lblTitulo.setStyle("-fx-font-size: 16px;");

        listaBacklog = new ListView<>();
        configurarEstiloLista(listaBacklog);
        listaBacklog.setCellFactory(callbackCelulas());
        configurarDragAndDrop(listaBacklog, "Sem Frente", "#95a5a6");
        VBox.setVgrow(listaBacklog, Priority.ALWAYS);

        box.getChildren().addAll(lblTitulo, listaBacklog);

        if (!frentesVisiveis.contains("Sem Frente")) {
            box.setVisible(false);
            box.setManaged(false);
        }

        return box;
    }

    // --- ATUALIZAÇÃO DAS COLUNAS ---
    private void atualizarTodasColunas() {
        containerFrentes.getChildren().clear();
        List<Maquina> todasMaquinas = maquinaService.listarTodas();

        // Atualiza Backlog
        if (frentesVisiveis.contains("Sem Frente")) {
            List<Maquina> dadosBacklog = filtrarMaquinas(todasMaquinas, "Sem Frente");
            listaBacklog.setItems(FXCollections.observableArrayList(dadosBacklog));

            // Atualiza contador do título do backlog de forma segura
            if (!((VBox)listaBacklog.getParent()).getChildren().isEmpty()) {
                Label lbl = (Label)((VBox)listaBacklog.getParent()).getChildren().get(0);
                lbl.setText("📦 Backlog (" + dadosBacklog.size() + ")");
            }
        }

        // Renderiza colunas visíveis
        List<FrenteTrabalho> frentes = frenteService.listarTodas();
        for (FrenteTrabalho f : frentes) {
            if (frentesVisiveis.contains(f.getNome())) {
                containerFrentes.getChildren().add(criarColunaFrente(f, todasMaquinas));
            }
        }
    }

    private VBox criarColunaFrente(FrenteTrabalho frente, List<Maquina> todasMaquinas) {
        VBox coluna = new VBox(5);
        coluna.setMinWidth(300);
        coluna.setPrefWidth(300);
        coluna.setMaxWidth(300);
        coluna.setPadding(new Insets(5));

        // TEMA: A coluna vira um Card
        coluna.getStyleClass().add("card");

        // Borda superior colorida (Cor da Frente) + Bordas laterais sutis do tema
        coluna.setStyle("-fx-border-color: " + frente.getCorHex() + " -color-border -color-border -color-border; -fx-border-width: 4 1 1 1;");

        // Lista
        ListView<Maquina> lista = new ListView<>();
        configurarEstiloLista(lista);
        lista.setCellFactory(callbackCelulas());
        configurarDragAndDrop(lista, frente.getNome(), frente.getCorHex());
        VBox.setVgrow(lista, Priority.ALWAYS);

        // Dados
        List<Maquina> dados = filtrarMaquinas(todasMaquinas, frente.getNome());
        lista.setItems(FXCollections.observableArrayList(dados));

        // Cabeçalho
        Label lblTitulo = new Label(frente.getNome());
        // Título colorido com a cor da frente para destaque
        lblTitulo.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: " + frente.getCorHex() + ";");

        Label lblContador = new Label(dados.size() + " un.");
        // Texto secundário (segue o tema)
        lblContador.getStyleClass().add("texto-destaque");
        lblContador.setStyle("-fx-font-size: 12px; -fx-opacity: 0.7;");

        HBox header = new HBox(10, lblTitulo, lblContador);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 5, 0));

        coluna.getChildren().addAll(header, lista);
        return coluna;
    }

    private void configurarEstiloLista(ListView<Maquina> lista) {
        // Remove seleção azul padrão
        lista.setStyle("-fx-selection-bar: transparent; -fx-selection-bar-non-focused: transparent; -fx-focus-color: transparent; -fx-cell-focus-inner-border: transparent; -fx-background-color: transparent;");
    }

    private List<Maquina> filtrarMaquinas(List<Maquina> origem, String nomeFrente) {
        return origem.stream().filter(m -> {
            boolean pertence = (m.getFrenteTrabalho() != null && m.getFrenteTrabalho().equals(nomeFrente)) ||
                    (m.getFrenteTrabalho() == null && nomeFrente.equals("Sem Frente"));
            if (!pertence) return false;

            if (!textoBusca.isEmpty()) {
                String busca = textoBusca.toLowerCase();
                if (!m.getNumeroFrota().toLowerCase().contains(busca) &&
                        !m.getDescricao().toLowerCase().contains(busca)) return false;
            }
            if (!gestorSelecionado.equals("Todos")) {
                if (m.getGestorResponsavel() == null || !m.getGestorResponsavel().equals(gestorSelecionado)) return false;
            }
            return true;
        }).collect(Collectors.toList());
    }

    // --- CÉLULAS (CARTÕES DE MÁQUINA) ---
    private Callback<ListView<Maquina>, ListCell<Maquina>> callbackCelulas() {
        return param -> new ListCell<>() {
            @Override
            protected void updateItem(Maquina m, boolean empty) {
                super.updateItem(m, empty);
                if (empty || m == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle("-fx-background-color: transparent;");
                } else {
                    VBox card = new VBox(3);
                    card.setPadding(new Insets(8));

                    String corLateral = m.getStatusCor() != null ? m.getStatusCor() : "#95a5a6";

                    // TEMA: O cartão da máquina também é um 'card' CSS
                    card.getStyleClass().add("card");

                    // Adiciona borda esquerda colorida (status da máquina) e bordas sutis
                    // Removemos background-color: white fixo!
                    card.setStyle("-fx-border-color: -color-border -color-border -color-border " + corLateral + "; -fx-border-width: 1 1 1 6;");

                    Label lblFrota = new Label("🚜 " + m.getNumeroFrota());
                    // Texto principal: herda cor do tema (preto no light, branco no dark)
                    lblFrota.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

                    Label lblDesc = new Label(m.getDescricao());
                    // Texto secundário: usa opacity para ficar cinza adaptável
                    lblDesc.setStyle("-fx-font-size: 11px; -fx-opacity: 0.8;");

                    Label lblGestor = new Label("👤 " + (m.getGestorResponsavel() != null ? m.getGestorResponsavel() : "-"));
                    lblGestor.setStyle("-fx-font-size: 10px; -fx-opacity: 0.6; -fx-font-style: italic;");

                    card.getChildren().addAll(lblFrota, lblDesc, lblGestor);

                    setGraphic(card);
                    setStyle("-fx-background-color: transparent; -fx-padding: 3;");
                }
            }
        };
    }

    // --- DRAG & DROP (Mantido Original) ---
    private void configurarDragAndDrop(ListView<Maquina> lista, String nomeFrenteDestino, String corDestino) {
        lista.setOnDragDetected(event -> {
            Maquina selecionada = lista.getSelectionModel().getSelectedItem();
            if (selecionada != null) {
                Dragboard db = lista.startDragAndDrop(TransferMode.MOVE);
                ClipboardContent content = new ClipboardContent();
                content.putString(selecionada.getNumeroFrota());
                db.setContent(content);
            }
            event.consume();
        });

        lista.setOnDragOver(event -> {
            if (event.getGestureSource() != lista && event.getDragboard().hasString()) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });

        lista.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean sucesso = false;
            if (db.hasString()) {
                String numeroFrota = db.getString();
                maquinaService.atualizarFrenteTrabalho(numeroFrota, nomeFrenteDestino);

                if (nomeFrenteDestino.equals("Sem Frente")) {
                    maquinaService.atualizarCorDaMaquina(numeroFrota, "#95a5a6");
                } else {
                    maquinaService.atualizarCorDaMaquina(numeroFrota, corDestino);
                }
                atualizarTodasColunas();
                sucesso = true;
            }
            event.setDropCompleted(sucesso);
            event.consume();
        });
    }

    // --- BARRA DE FERRAMENTAS (Mantida Original com Ajustes de Tema) ---
    private HBox criarBarraFerramentas() {
        HBox toolbar = new HBox(15);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(10));
        // TEMA: Barra é um card
        toolbar.getStyleClass().add("card");

        // Label Filtros
        Label lblFiltro = new Label("Filtros:");
        lblFiltro.setStyle("-fx-font-weight: bold; -fx-opacity: 0.7;");

        // Filtro Texto
        TextField txtBuscaField = new TextField();
        txtBuscaField.setPromptText("🔍 Filtrar...");
        txtBuscaField.textProperty().addListener((o, old, novo) -> {
            this.textoBusca = novo;
            atualizarTodasColunas();
        });

        // Filtro Gestor
        ComboBox<String> cmbGestor = new ComboBox<>();
        cmbGestor.getItems().add("Todos");
        cmbGestor.setValue("Todos");
        cmbGestor.setOnMouseClicked(e -> {
            List<String> g = maquinaService.listarTodas().stream()
                    .map(Maquina::getGestorResponsavel).filter(s->s!=null && !s.isEmpty())
                    .distinct().sorted().collect(Collectors.toList());
            cmbGestor.getItems().setAll("Todos");
            cmbGestor.getItems().addAll(g);
        });
        cmbGestor.setOnAction(e -> {
            this.gestorSelecionado = cmbGestor.getValue();
            atualizarTodasColunas();
        });

        // MENU DE COLUNAS
        menuColunas = new MenuButton("Exibir Frentes 👁️");
        // CSS para o menu button ficar coerente
        menuColunas.setStyle("-fx-background-color: -fx-control-inner-background; -fx-border-color: -color-border; -fx-border-radius: 3;");

        MenuItem itemTodos = new MenuItem("✅ Marcar Todos");
        itemTodos.setOnAction(e -> {
            carregarTodasFrentesNoFiltro();
            atualizarChecksDoMenu(true);
            rootLayout.setCenter(render(rootLayout));
        });

        MenuItem itemNenhum = new MenuItem("❌ Desmarcar Todos");
        itemNenhum.setOnAction(e -> {
            frentesVisiveis.clear();
            atualizarChecksDoMenu(false);
            rootLayout.setCenter(render(rootLayout));
        });

        menuColunas.getItems().addAll(itemTodos, itemNenhum, new SeparatorMenuItem());

        CheckMenuItem itemSemFrente = new CheckMenuItem("Sem Frente");
        itemSemFrente.setSelected(frentesVisiveis.contains("Sem Frente"));
        itemSemFrente.setOnAction(e -> toggleFrente("Sem Frente", itemSemFrente.isSelected()));
        menuColunas.getItems().add(itemSemFrente);

        frenteService.listarTodas().forEach(f -> {
            CheckMenuItem item = new CheckMenuItem(f.getNome());
            item.setSelected(frentesVisiveis.contains(f.getNome()));
            item.setOnAction(e -> toggleFrente(f.getNome(), item.isSelected()));
            menuColunas.getItems().add(item);
        });

        Button btnReset = new Button("🔄 Reset");
        btnReset.setStyle("-fx-border-color: -color-border; -fx-cursor: hand;");
        btnReset.setOnAction(e -> {
            textoBusca = ""; txtBuscaField.clear();
            gestorSelecionado = "Todos"; cmbGestor.setValue("Todos");
            carregarTodasFrentesNoFiltro();
            rootLayout.setCenter(render(rootLayout));
        });

        toolbar.getChildren().addAll(lblFiltro, txtBuscaField, cmbGestor, menuColunas, new Separator(javafx.geometry.Orientation.VERTICAL), btnReset);
        return toolbar;
    }

    private void atualizarChecksDoMenu(boolean selecionado) {
        for (MenuItem item : menuColunas.getItems()) {
            if (item instanceof CheckMenuItem) {
                ((CheckMenuItem) item).setSelected(selecionado);
            }
        }
    }

    private void toggleFrente(String nome, boolean selecionado) {
        if (selecionado) frentesVisiveis.add(nome);
        else frentesVisiveis.remove(nome);

        if (nome.equals("Sem Frente")) {
            rootLayout.setCenter(render(rootLayout));
        } else {
            atualizarTodasColunas();
        }
    }
}