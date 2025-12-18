package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.Maquina;
import com.uendel.pimssupport.service.FrenteTrabalhoService;
import com.uendel.pimssupport.service.MaquinaService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class TelaCadastro {

    @Autowired
    private MaquinaService maquinaService;
    @Autowired
    private FrenteTrabalhoService frenteService;

    // Estado para edição
    private Long idEdicao = null;
    private TextField txtFrota, txtDescricao, txtGestor;
    private ComboBox<String> cbFrente;
    private Button btnSalvar;

    public VBox render() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(20));
        layout.getStyleClass().add("painel-fundo"); // Fundo do tema

        // --- 1. CABEÇALHO ---
        HBox header = new HBox();
        header.setPadding(new Insets(20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("card"); // Estilo Card

        Label lblTitulo = new Label("Central de Cadastros e Frotas");
        lblTitulo.getStyleClass().add("titulo-grande");

        Label lblSub = new Label("Gerencie máquinas, importações e migrações.");
        lblSub.getStyleClass().add("texto-comum");
        lblSub.setStyle("-fx-opacity: 0.6; -fx-font-size: 12px;");

        VBox titulos = new VBox(2, lblTitulo, lblSub);
        header.getChildren().add(titulos);

        // --- 2. SISTEMA DE ABAS ---
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        // Ajuste de estilo para o TabPane se integrar ao tema
        tabPane.setStyle("-fx-background-color: transparent;");

        // Aba 1: Individual
        Tab tabIndividual = new Tab("📝 Individual (Criar/Editar)", criarFormularioIndividual());

        // Aba 2: Lote
        Tab tabLote = new Tab("📦 Operações em Lote", criarOperacoesLote());

        tabPane.getTabs().addAll(tabIndividual, tabLote);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        layout.getChildren().addAll(header, tabPane);
        return layout;
    }

    // --- ABA 1: FORMULÁRIO INDIVIDUAL ---
    private VBox criarFormularioIndividual() {
        VBox container = new VBox(20);
        container.setPadding(new Insets(25));
        container.getStyleClass().add("card"); // O formulário é um cartão flutuante

        // --- ÁREA DE BUSCA (ESTILO DIFERENCIADO) ---
        HBox boxBusca = new HBox(15);
        boxBusca.setAlignment(Pos.CENTER_LEFT);
        boxBusca.setPadding(new Insets(15));
        // Um fundo sutil para diferenciar a área de busca
        boxBusca.setStyle("-fx-background-color: -color-bg-app; -fx-background-radius: 5; -fx-border-color: -color-border; -fx-border-radius: 5;");

        Label lblBusca = new Label("Editar Existente:");
        lblBusca.getStyleClass().add("texto-destaque");

        TextField txtBuscaEdicao = new TextField();
        txtBuscaEdicao.setPromptText("Digite a Frota...");
        txtBuscaEdicao.setPrefWidth(200);

        Button btnBuscar = new Button("🔍 Buscar");
        configurarBotaoAnimado(btnBuscar, "#3498db"); // Azul
        btnBuscar.setOnAction(e -> carregarParaEdicao(txtBuscaEdicao.getText()));

        boxBusca.getChildren().addAll(lblBusca, txtBuscaEdicao, btnBuscar);

        // --- FORMULÁRIO ---
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(15);

        txtFrota = new TextField();
        txtDescricao = new TextField();
        txtGestor = new TextField();
        cbFrente = new ComboBox<>();
        cbFrente.setMaxWidth(Double.MAX_VALUE);

        // Carrega frentes
        try {
            frenteService.listarTodas().forEach(f -> cbFrente.getItems().add(f.getNome()));
        } catch (Exception e) {}

        // Adiciona campos usando helper para labels estilizados
        grid.add(criarLabelCampo("Número de Frota:"), 0, 0); grid.add(txtFrota, 1, 0);
        grid.add(criarLabelCampo("Descrição:"), 0, 1); grid.add(txtDescricao, 1, 1);
        grid.add(criarLabelCampo("Gestor Atual:"), 0, 2); grid.add(txtGestor, 1, 2);
        grid.add(criarLabelCampo("Frente de Trabalho:"), 0, 3); grid.add(cbFrente, 1, 3);

        // Colunas crescem
        ColumnConstraints col1 = new ColumnConstraints();
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col1, col2);

        // --- BOTÕES DE AÇÃO ---
        HBox botoes = new HBox(15);
        botoes.setAlignment(Pos.CENTER_RIGHT);
        botoes.setPadding(new Insets(10, 0, 0, 0));

        Button btnLimpar = new Button("🧹 Limpar / Novo");
        configurarBotaoAnimado(btnLimpar, "#95a5a6"); // Cinza
        btnLimpar.setOnAction(e -> limparFormulario());

        btnSalvar = new Button("💾 Salvar Máquina");
        configurarBotaoAnimado(btnSalvar, "#27ae60"); // Verde
        btnSalvar.setOnAction(e -> salvarMaquina());

        botoes.getChildren().addAll(btnLimpar, btnSalvar);

        container.getChildren().addAll(
                boxBusca,
                new Separator(),
                new Label("Dados do Equipamento"), // Título da seção
                grid,
                new Separator(),
                botoes
        );

        return container;
    }

    private void salvarMaquina() {
        try {
            Maquina m = new Maquina();
            m.setId(idEdicao);
            m.setNumeroFrota(txtFrota.getText());
            m.setDescricao(txtDescricao.getText());
            m.setGestorResponsavel(txtGestor.getText());
            m.setFrenteTrabalho(cbFrente.getValue());

            if (idEdicao == null) m.setStatusCor("#2ecc71");
            else {
                Optional<Maquina> original = maquinaService.buscarPorFrota(txtFrota.getText());
                original.ifPresent(val -> m.setStatusCor(val.getStatusCor()));
            }

            maquinaService.salvarMaquina(m);
            mostrarAlerta("Sucesso", "Dados salvos com sucesso!");
            limparFormulario();
        } catch (Exception ex) {
            mostrarAlerta("Erro", ex.getMessage());
        }
    }

    private void carregarParaEdicao(String frota) {
        Optional<Maquina> opt = maquinaService.buscarPorFrota(frota);
        if (opt.isPresent()) {
            Maquina m = opt.get();
            idEdicao = m.getId();
            txtFrota.setText(m.getNumeroFrota());
            txtDescricao.setText(m.getDescricao());
            txtGestor.setText(m.getGestorResponsavel());
            cbFrente.setValue(m.getFrenteTrabalho());

            btnSalvar.setText("🔄 Atualizar Máquina");
            configurarBotaoAnimado(btnSalvar, "#2980b9"); // Muda cor para azul (update)
        } else {
            mostrarAlerta("Não Encontrado", "Frota não encontrada: " + frota);
        }
    }

    private void limparFormulario() {
        idEdicao = null;
        txtFrota.clear(); txtDescricao.clear(); txtGestor.clear(); cbFrente.setValue(null);
        btnSalvar.setText("💾 Salvar Nova Máquina");
        configurarBotaoAnimado(btnSalvar, "#27ae60"); // Volta para verde
    }

    // --- ABA 2: OPERAÇÕES EM LOTE ---
    private VBox criarOperacoesLote() {
        VBox container = new VBox(20);
        container.setPadding(new Insets(10)); // Padding menor pois teremos cards internos

        // 1. CARD IMPORTAÇÃO EXCEL
        VBox boxExcel = new VBox(15);
        boxExcel.setPadding(new Insets(20));
        boxExcel.getStyleClass().add("card");

        Label lblExcel = new Label("📥 Importar Excel (.xlsx)");
        lblExcel.getStyleClass().add("titulo-grande");
        lblExcel.setStyle("-fx-font-size: 16px;");

        Label lblInstrucao = new Label("Formato esperado: Coluna A = Frota | Coluna B = Descrição | Coluna C = Gestor");
        lblInstrucao.getStyleClass().add("texto-comum");
        lblInstrucao.setStyle("-fx-opacity: 0.7; -fx-font-style: italic;");

        Button btnImportar = new Button("📂 Selecionar Arquivo");
        configurarBotaoAnimado(btnImportar, "#8e44ad"); // Roxo
        btnImportar.setMaxWidth(Double.MAX_VALUE);
        btnImportar.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Arquivos Excel", "*.xlsx"));
            File file = fileChooser.showOpenDialog(null);
            if (file != null) {
                try {
                    String resultado = maquinaService.importarExcel(file);
                    mostrarAlerta("Resultado", resultado);
                } catch (Exception ex) {
                    mostrarAlerta("Erro", ex.getMessage());
                }
            }
        });
        boxExcel.getChildren().addAll(lblExcel, lblInstrucao, new Separator(), btnImportar);

        // 2. CARD MIGRAÇÃO DE GESTORES
        VBox boxMigracao = new VBox(15);
        boxMigracao.setPadding(new Insets(20));
        boxMigracao.getStyleClass().add("card");

        Label lblMigracao = new Label("🔄 Transferência de Gestão em Lote");
        lblMigracao.getStyleClass().add("titulo-grande");
        lblMigracao.setStyle("-fx-font-size: 16px;");

        Label lblDescMigracao = new Label("Transfere todas as máquinas de um gestor antigo para um novo.");
        lblDescMigracao.getStyleClass().add("texto-comum");
        lblDescMigracao.setStyle("-fx-opacity: 0.7;");

        GridPane gridMig = new GridPane();
        gridMig.setHgap(15); gridMig.setVgap(15);

        ComboBox<String> cbDeGestor = new ComboBox<>();
        cbDeGestor.setPromptText("Selecione o Antigo Gestor");
        cbDeGestor.setMaxWidth(Double.MAX_VALUE);
        cbDeGestor.setOnMouseClicked(e -> {
            cbDeGestor.getItems().clear();
            List<String> gestores = maquinaService.listarTodas().stream()
                    .map(Maquina::getGestorResponsavel)
                    .filter(g -> g != null && !g.isEmpty())
                    .distinct().sorted().collect(Collectors.toList());
            cbDeGestor.getItems().addAll(gestores);
        });

        TextField txtParaGestor = new TextField();
        txtParaGestor.setPromptText("Digite o Novo Gestor");

        gridMig.add(criarLabelCampo("De (Sai):"), 0, 0); gridMig.add(cbDeGestor, 1, 0);
        gridMig.add(criarLabelCampo("Para (Entra):"), 0, 1); gridMig.add(txtParaGestor, 1, 1);

        ColumnConstraints cc1 = new ColumnConstraints();
        ColumnConstraints cc2 = new ColumnConstraints(); cc2.setHgrow(Priority.ALWAYS);
        gridMig.getColumnConstraints().addAll(cc1, cc2);

        Button btnMigrar = new Button("🚀 Transferir Todos");
        configurarBotaoAnimado(btnMigrar, "#e67e22"); // Laranja
        btnMigrar.setMaxWidth(Double.MAX_VALUE);

        btnMigrar.setOnAction(e -> {
            String antigo = cbDeGestor.getValue();
            String novo = txtParaGestor.getText();
            if (antigo != null && !novo.isEmpty()) {
                int qtd = maquinaService.migrarGestor(antigo, novo);
                mostrarAlerta("Sucesso", "Transferência Concluída! " + qtd + " máquinas migradas.");
                txtParaGestor.clear();
            } else {
                mostrarAlerta("Atenção", "Preencha ambos os campos.");
            }
        });

        boxMigracao.getChildren().addAll(lblMigracao, lblDescMigracao, new Separator(), gridMig, btnMigrar);

        container.getChildren().addAll(boxExcel, boxMigracao);
        return container;
    }

    // --- HELPER DE UI ---
    private Label criarLabelCampo(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("label-campo"); // Usa classe do CSS
        return l;
    }

    private void configurarBotaoAnimado(Button btn, String corHex) {
        btn.getStyleClass().add("button");
        btn.setStyle("-fx-background-color: " + corHex + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");

        // Efeito de Levitação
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

    private void mostrarAlerta(String titulo, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}