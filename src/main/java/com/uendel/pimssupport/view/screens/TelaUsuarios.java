package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.Perfil;
import com.uendel.pimssupport.model.Usuario;
import com.uendel.pimssupport.repository.UsuarioRepository;
import com.uendel.pimssupport.service.AuthService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

@Component
public class TelaUsuarios {

    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private AuthService authService;

    private Consumer<Void> onVoltar;

    // UI Components
    private TableView<Usuario> tabela;
    private TextField txtNome;
    private TextField txtLogin;
    private ComboBox<Perfil> cbPerfil;
    private CheckBox chkAtivo;

    // Checkboxes de Permissões
    private CheckBox chkDash, chkPainel, chkAbrirOS, chkGerirOS, chkCadastros, chkRelatorios;

    // Estado (Controle de Edição)
    private Usuario usuarioEmEdicao = null; // Se null, é criação. Se preenchido, é edição.
    private Button btnSalvar;
    private Label lblTituloForm;

    public void setNavegacao(Consumer<Void> acaoVoltar) { this.onVoltar = acaoVoltar; }

    public VBox render() {
        VBox layout = new VBox(0);
        layout.getStyleClass().add("painel-fundo");

        // Header
        HBox header = new HBox(20);
        header.setPadding(new Insets(15, 25, 15, 25));
        header.getStyleClass().add("card");
        header.setAlignment(Pos.CENTER_LEFT);

        Button btnVoltar = new Button("⬅ Voltar");
        configurarBotaoAnimado(btnVoltar, "#7f8c8d");
        btnVoltar.setOnAction(e -> { if (onVoltar != null) onVoltar.accept(null); });

        VBox titulos = new VBox(2);
        Label titulo = new Label("Gestão de Usuários e Acessos");
        titulo.getStyleClass().add("titulo-grande");
        Label sub = new Label("Controle perfis, senhas e permissões de tela.");
        sub.getStyleClass().add("texto-comum");
        titulos.getChildren().addAll(titulo, sub);

        header.getChildren().addAll(btnVoltar, titulos);

        // Split Layout
        SplitPane split = new SplitPane();
        split.getStyleClass().add("split-pane-modern");
        split.setStyle("-fx-background-color: transparent; -fx-padding: 10;");

        split.getItems().addAll(criarFormulario(), criarTabela());
        split.setDividerPositions(0.40); // 40% para formulário (aumentei pois tem mais opções)

        VBox.setVgrow(split, Priority.ALWAYS);
        layout.getChildren().addAll(header, split);

        atualizarTabela();
        limparCampos(); // Garante estado inicial

        return layout;
    }

    private VBox criarFormulario() {
        VBox box = new VBox(15);
        box.setPadding(new Insets(20));
        box.getStyleClass().add("card");

        lblTituloForm = new Label("Novo Cadastro");
        lblTituloForm.getStyleClass().add("texto-destaque");

        txtNome = new TextField(); txtNome.setPromptText("Nome Completo");
        txtLogin = new TextField(); txtLogin.setPromptText("Login (Ex: joao.silva)");

        cbPerfil = new ComboBox<>();
        cbPerfil.setItems(FXCollections.observableArrayList(Perfil.values()));
        cbPerfil.setMaxWidth(Double.MAX_VALUE);
        cbPerfil.setPromptText("Selecione o Cargo");
        // Ao mudar perfil, sugere permissões padrão
        cbPerfil.setOnAction(e -> sugerirPermissoesPorPerfil());

        chkAtivo = new CheckBox("Usuário Ativo (Pode logar)");
        chkAtivo.setSelected(true);

        // --- ÁREA DE PERMISSÕES ---
        Label lblPermissoes = new Label("Acessos Permitidos:");
        lblPermissoes.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-fg-secondary;");

        FlowPane flowPermissoes = new FlowPane(10, 10);
        chkDash = new CheckBox("Dashboards");
        chkPainel = new CheckBox("Painel Operacional");
        chkAbrirOS = new CheckBox("Abrir OS");
        chkGerirOS = new CheckBox("Gerenciar OS");
        chkCadastros = new CheckBox("Cadastros Gerais");
        chkRelatorios = new CheckBox("Relatórios / BI");

        flowPermissoes.getChildren().addAll(chkDash, chkPainel, chkAbrirOS, chkGerirOS, chkCadastros, chkRelatorios);

        // Botões
        btnSalvar = new Button("💾 Salvar Usuário");
        configurarBotaoAnimado(btnSalvar, "#27ae60");
        btnSalvar.setMaxWidth(Double.MAX_VALUE);
        btnSalvar.setOnAction(e -> salvarUsuario());

        Button btnCancelar = new Button("❌ Cancelar / Limpar");
        configurarBotaoAnimado(btnCancelar, "#95a5a6");
        btnCancelar.setMaxWidth(Double.MAX_VALUE);
        btnCancelar.setOnAction(e -> limparCampos());

        box.getChildren().addAll(
                lblTituloForm,
                criarCampo("Nome", txtNome),
                criarCampo("Login", txtLogin),
                criarCampo("Cargo / Perfil", cbPerfil),
                chkAtivo,
                new Separator(),
                lblPermissoes, flowPermissoes,
                new Separator(),
                btnSalvar, btnCancelar
        );
        return box;
    }

    private VBox criarTabela() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(0, 0, 0, 10));

        tabela = new TableView<>();
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Usuario, String> colNome = new TableColumn<>("Nome");
        colNome.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getNomeCompleto()));

        TableColumn<Usuario, String> colLogin = new TableColumn<>("Login");
        colLogin.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getLogin()));

        TableColumn<Usuario, String> colPerfil = new TableColumn<>("Cargo");
        colPerfil.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getPerfil().getLabel()));

        TableColumn<Usuario, Usuario> colAcoes = new TableColumn<>("Ações");
        colAcoes.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue()));
        colAcoes.setCellFactory(param -> new TableCell<>() {
            @Override
            protected void updateItem(Usuario u, boolean empty) {
                super.updateItem(u, empty);
                if (empty || u == null) { setGraphic(null); }
                else {
                    Button btnReset = new Button("🔑 Reset");
                    btnReset.setStyle("-fx-font-size: 10px; -fx-background-color: #e67e22; -fx-text-fill: white; cursor: hand;");
                    btnReset.setOnAction(e -> resetarSenha(u));
                    setGraphic(btnReset);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        tabela.getColumns().addAll(colNome, colLogin, colPerfil, colAcoes);

        // Listener de Seleção para EDIÇÃO
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, old, novo) -> {
            if (novo != null) carregarUsuarioParaEdicao(novo);
        });

        VBox.setVgrow(tabela, Priority.ALWAYS);
        box.getChildren().add(tabela);
        return box;
    }

    // --- LÓGICA DE DADOS ---

    private void carregarUsuarioParaEdicao(Usuario u) {
        this.usuarioEmEdicao = u;
        lblTituloForm.setText("Editando: " + u.getLogin());
        btnSalvar.setText("🔄 Atualizar Usuário");
        btnSalvar.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-weight: bold;");

        txtNome.setText(u.getNomeCompleto());
        txtLogin.setText(u.getLogin());
        cbPerfil.setValue(u.getPerfil());
        chkAtivo.setSelected(u.isAtivo());

        // Carrega CheckBoxes
        Set<String> perms = u.getAcessos();
        chkDash.setSelected(perms.contains("DASH"));
        chkPainel.setSelected(perms.contains("PAINEL"));
        chkAbrirOS.setSelected(perms.contains("ABRIR_OS"));
        chkGerirOS.setSelected(perms.contains("GERIR_OS"));
        chkCadastros.setSelected(perms.contains("CADASTROS"));
        chkRelatorios.setSelected(perms.contains("RELATORIOS"));
    }

    private void salvarUsuario() {
        try {
            if (txtNome.getText().isEmpty() || txtLogin.getText().isEmpty() || cbPerfil.getValue() == null) {
                mostrarAlerta("Erro", "Campos obrigatórios vazios.");
                return;
            }

            // Verifica duplicidade de login (apenas se mudou o login ou é novo)
            if (usuarioEmEdicao == null || !usuarioEmEdicao.getLogin().equals(txtLogin.getText())) {
                if (usuarioRepo.existsByLogin(txtLogin.getText())) {
                    mostrarAlerta("Erro", "Login já existe!");
                    return;
                }
            }

            Usuario u = (usuarioEmEdicao == null) ? new Usuario() : usuarioEmEdicao;

            u.setNomeCompleto(txtNome.getText());
            u.setLogin(txtLogin.getText());
            u.setPerfil(cbPerfil.getValue());
            u.setAtivo(chkAtivo.isSelected());

            // Coleta Permissões
            Set<String> perms = new HashSet<>();
            if (chkDash.isSelected()) perms.add("DASH");
            if (chkPainel.isSelected()) perms.add("PAINEL");
            if (chkAbrirOS.isSelected()) perms.add("ABRIR_OS");
            if (chkGerirOS.isSelected()) perms.add("GERIR_OS");
            if (chkCadastros.isSelected()) perms.add("CADASTROS");
            if (chkRelatorios.isSelected()) perms.add("RELATORIOS");
            u.setAcessos(perms);

            // Se for novo, gera senha
            if (u.getId() == null) {
                String senhaTemp = authService.gerarSenhaInicial();
                u.setSenha(senhaTemp);
                u.setPrimeiroAcesso(true);
                usuarioRepo.save(u);
                mostrarAlertaCopia("Sucesso", "Usuário criado!\nSenha Temporária: " + senhaTemp);
            } else {
                usuarioRepo.save(u);
                mostrarAlerta("Sucesso", "Usuário atualizado com sucesso.");
            }

            limparCampos();
            atualizarTabela();

        } catch (Exception ex) { mostrarAlerta("Erro", ex.getMessage()); }
    }

    private void limparCampos() {
        usuarioEmEdicao = null;
        lblTituloForm.setText("Novo Cadastro");
        btnSalvar.setText("💾 Salvar Usuário");
        configurarBotaoAnimado(btnSalvar, "#27ae60"); // Volta a ser verde

        txtNome.clear();
        txtLogin.clear();
        cbPerfil.setValue(null);
        chkAtivo.setSelected(true);
        tabela.getSelectionModel().clearSelection();

        // Limpa checks
        chkDash.setSelected(false); chkPainel.setSelected(false);
        chkAbrirOS.setSelected(false); chkGerirOS.setSelected(false);
        chkCadastros.setSelected(false); chkRelatorios.setSelected(false);
    }

    private void sugerirPermissoesPorPerfil() {
        if (usuarioEmEdicao != null) return; // Não sobrescreve se estiver editando
        Perfil p = cbPerfil.getValue();
        if (p == null) return;

        // Reseta
        chkDash.setSelected(false); chkPainel.setSelected(false);
        chkAbrirOS.setSelected(false); chkGerirOS.setSelected(false);
        chkCadastros.setSelected(false); chkRelatorios.setSelected(false);

        if (p == Perfil.ADMIN) {
            chkDash.setSelected(true); chkPainel.setSelected(true);
            chkAbrirOS.setSelected(true); chkGerirOS.setSelected(true);
            chkCadastros.setSelected(true); chkRelatorios.setSelected(true);
        } else if (p == Perfil.GESTOR) {
            chkDash.setSelected(true); chkGerirOS.setSelected(true);
            chkRelatorios.setSelected(true);
        } else if (p == Perfil.OPERADOR) {
            chkPainel.setSelected(true); chkAbrirOS.setSelected(true);
        }
    }

    // ... (Métodos resetarSenha, atualizarTabela, criarCampo, configurarBotao, mostrarAlerta mantidos iguais) ...
    // Vou reescrever os helpers aqui para garantir que você tenha o arquivo completo:

    private void resetarSenha(Usuario u) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Resetar"); confirm.setHeaderText("Resetar senha de " + u.getLogin() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            String nova = authService.resetarSenha(u);
            mostrarAlertaCopia("Senha Resetada", "Nova senha: " + nova);
        }
    }

    private void atualizarTabela() { tabela.setItems(FXCollections.observableArrayList(usuarioRepo.findAll())); }

    private VBox criarCampo(String label, javafx.scene.Node campo) {
        Label l = new Label(label); l.getStyleClass().add("label-campo");
        return new VBox(5, l, campo);
    }

    private void configurarBotaoAnimado(Button btn, String corHex) {
        btn.getStyleClass().add("button");
        btn.setStyle("-fx-background-color: " + corHex + "; -fx-text-fill: white; -fx-font-weight: bold; cursor: hand;");
    }

    private void mostrarAlerta(String t, String m) {
        Alert a = new Alert(Alert.AlertType.INFORMATION); a.setTitle(t); a.setContentText(m); a.showAndWait();
    }

    private void mostrarAlertaCopia(String t, String m) {
        TextArea ta = new TextArea(m); ta.setEditable(false); ta.setWrapText(true);
        Alert a = new Alert(Alert.AlertType.INFORMATION); a.setTitle(t); a.getDialogPane().setContent(ta); a.showAndWait();
    }
}