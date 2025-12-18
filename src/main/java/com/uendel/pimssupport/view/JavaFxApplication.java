package com.uendel.pimssupport.view;

import com.uendel.pimssupport.PimsSupportApplication;
import com.uendel.pimssupport.model.Perfil;
import com.uendel.pimssupport.model.Usuario;
import com.uendel.pimssupport.service.AuthService;
import com.uendel.pimssupport.service.FrenteTrabalhoService;
import com.uendel.pimssupport.service.NotificationService;
import com.uendel.pimssupport.service.ThemeService;
import com.uendel.pimssupport.view.screens.*;
import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class JavaFxApplication extends Application {

    private ConfigurableApplicationContext applicationContext;

    // --- TELAS ---
    private TelaLogin telaLogin;
    private TelaHome telaHome;
    private TelaCadastro telaCadastro;
    private TelaListagem telaListagem;
    private TelaGestaoVisual telaGestaoVisual;
    private TelaConfiguracao telaConfiguracao;
    private TelaFuncionarios telaFuncionarios;
    private TelaTipoAtendimento telaTipoAtendimento;
    private TelaAberturaOS telaAberturaOS;
    private TelaGestaoOS telaGestaoOS;
    private TelaPainelAcompanhamento telaPainelAcompanhamento;
    private TelaTemas telaTemas;
    private TelaUsuarios telaUsuarios;
    private TelaImportacao telaImportacao;
    private TelaBackup telaBackup;

    // --- SERVIÇOS ---
    private AuthService authService;
    private FrenteTrabalhoService frenteService;
    private ThemeService themeService;
    private NotificationService notificationService;

    // --- LAYOUT ---
    private StackPane rootContainer;
    private BorderPane mainLayout;
    private VBox sideMenu;
    private boolean menuAberto = true;

    @Override
    public void init() {
        applicationContext = new SpringApplicationBuilder(PimsSupportApplication.class).run();

        // Injeção de Telas
        telaLogin = applicationContext.getBean(TelaLogin.class);
        telaHome = applicationContext.getBean(TelaHome.class);
        telaCadastro = applicationContext.getBean(TelaCadastro.class);
        telaListagem = applicationContext.getBean(TelaListagem.class);
        telaGestaoVisual = applicationContext.getBean(TelaGestaoVisual.class);
        telaConfiguracao = applicationContext.getBean(TelaConfiguracao.class);
        telaFuncionarios = applicationContext.getBean(TelaFuncionarios.class);
        telaTipoAtendimento = applicationContext.getBean(TelaTipoAtendimento.class);
        telaAberturaOS = applicationContext.getBean(TelaAberturaOS.class);
        telaGestaoOS = applicationContext.getBean(TelaGestaoOS.class);
        telaPainelAcompanhamento = applicationContext.getBean(TelaPainelAcompanhamento.class);
        telaTemas = applicationContext.getBean(TelaTemas.class);
        telaUsuarios = applicationContext.getBean(TelaUsuarios.class);
        telaImportacao = applicationContext.getBean(TelaImportacao.class);
        telaBackup = applicationContext.getBean(TelaBackup.class);

        // Injeção de Serviços
        authService = applicationContext.getBean(AuthService.class);
        frenteService = applicationContext.getBean(FrenteTrabalhoService.class);
        themeService = applicationContext.getBean(ThemeService.class);
        notificationService = applicationContext.getBean(NotificationService.class);

        try { frenteService.criarPadroesSeVazio(); } catch (Exception e) {}
    }

    @Override
    public void start(Stage stage) {
        stage.setTitle("PIMS Support - Sistema Integrado de Gestão");
        // Ajuste de tamanho inicial para evitar redimensionamentos bruscos
        stage.setWidth(1280);
        stage.setHeight(720);

        mostrarTelaLogin(stage);
    }

    // --- FLUXO DE LOGIN ---

    private void mostrarTelaLogin(Stage stage) {
        StackPane loginRoot = telaLogin.render();

        telaLogin.setOnLoginSucesso(usuario -> {
            Platform.runLater(() -> {
                if (usuario.isPrimeiroAcesso()) {
                    mostrarDialogoTrocaSenhaObrigatoria(stage);
                } else {
                    iniciarSistemaPrincipal(stage);
                }
            });
        });

        Scene scene = new Scene(loginRoot);
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.show();
    }

    private void mostrarDialogoTrocaSenhaObrigatoria(Stage stage) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Segurança - Primeiro Acesso");
        dialog.setHeaderText("Definição de Senha Obrigatória");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK);

        PasswordField pass = new PasswordField(); pass.setPromptText("Nova Senha");
        PasswordField confirm = new PasswordField(); confirm.setPromptText("Confirme a Senha");

        VBox content = new VBox(10,
                new Label("Por segurança, você deve alterar sua senha inicial."),
                pass, confirm
        );
        content.setPadding(new javafx.geometry.Insets(20));
        dialog.getDialogPane().setContent(content);

        dialog.showAndWait().ifPresent(r -> {
            if (!pass.getText().isEmpty() && pass.getText().equals(confirm.getText())) {
                authService.trocarSenha(pass.getText());
                notificationService.sucesso("Senha definida com sucesso!");
                iniciarSistemaPrincipal(stage);
            } else {
                notificationService.erro("Senhas não conferem ou vazias.");
                mostrarTelaLogin(stage);
            }
        });
    }

    private void iniciarSistemaPrincipal(Stage stage) {
        rootContainer = new StackPane();
        rootContainer.getStyleClass().add("painel-fundo");
        rootContainer.setOpacity(0);

        mainLayout = new BorderPane();
        mainLayout.setStyle("-fx-background-color: transparent;");

        HBox topBar = criarTopBar(stage);
        mainLayout.setTop(topBar);

        sideMenu = criarMenuLateralAccordion(stage);
        mainLayout.setLeft(sideMenu);

        // Configurações de Navegação
        configurarNavegacaoHome();
        configurarNavegacaoPainel();
        configurarNavegacaoAberturaOS();
        configurarNavegacaoGestaoOS();
        configurarNavegacaoUsuarios();
        configurarNavegacaoImportacao();
        configurarNavegacaoBackup();

        // Inicia na Home
        mainLayout.setCenter(telaHome.render());

        rootContainer.getChildren().add(mainLayout);
        notificationService.setRootContainer(rootContainer);

        Scene scene = new Scene(rootContainer);
        themeService.registrarScene(scene);

        // Lógica de Maximização para evitar glitches visuais
        boolean estavaMaximized = stage.isMaximized();
        if (estavaMaximized) stage.setMaximized(false);
        stage.setScene(scene);

        Platform.runLater(() -> {
            if (estavaMaximized) {
                stage.setMaximized(true);
            } else {
                stage.setWidth(1400);
                stage.setHeight(800);
                stage.centerOnScreen();
            }
            rootContainer.requestLayout();
        });

        if (!stage.isShowing()) stage.show();

        FadeTransition ft = new FadeTransition(Duration.millis(800), rootContainer);
        ft.setToValue(1);
        ft.play();

        String nomeUser = AuthService.getUsuarioLogado() != null ? AuthService.getUsuarioLogado().getNomeCompleto() : "Usuário";
        notificationService.info("Bem-vindo(a), " + nomeUser + "!");
    }

    private void realizarLogoff(Stage stage) {
        FadeTransition ft = new FadeTransition(Duration.millis(400), rootContainer);
        ft.setToValue(0);
        ft.setOnFinished(e -> {
            authService.logoff();
            stage.close();
            Platform.runLater(() -> {
                mostrarTelaLogin(stage);
                stage.setMaximized(false);
                stage.setWidth(1280);
                stage.setHeight(720);
                stage.centerOnScreen();
                stage.show();
            });
        });
        ft.play();
    }

    private void trocarTela(Node novaTela) {
        // Método genérico que aceita qualquer Node (VBox, StackPane, etc)
        novaTela.setOpacity(0);
        mainLayout.setCenter(novaTela);
        FadeTransition ft = new FadeTransition(Duration.millis(300), novaTela);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();
    }

    private void abrirEmNovaJanela(String titulo, Node conteudo) {
        Stage novaStage = new Stage();
        novaStage.setTitle(titulo + " - PIMS Support");
        StackPane root = new StackPane(conteudo);
        root.getStyleClass().add("painel-fundo");
        Scene scene = new Scene(root, 1100, 700);
        themeService.registrarScene(scene);
        novaStage.setScene(scene);
        novaStage.centerOnScreen();
        novaStage.show();
    }

    // --- CONFIGURAÇÕES DE NAVEGAÇÃO ---
    private void configurarNavegacaoHome() {
        telaHome.setNavegacao(
                (v) -> trocarTela(telaAberturaOS.render()),
                (v) -> trocarTela(telaGestaoOS.render()),
                (v) -> trocarTela(telaListagem.render()),
                (v) -> trocarTela(telaPainelAcompanhamento.render())
        );
    }
    private void configurarNavegacaoAberturaOS() { telaAberturaOS.setNavegacao((v) -> trocarTela(telaHome.render())); }
    private void configurarNavegacaoGestaoOS() { telaGestaoOS.setNavegacao((v) -> trocarTela(telaHome.render())); }
    private void configurarNavegacaoUsuarios() { telaUsuarios.setNavegacao((v) -> trocarTela(telaHome.render())); }
    private void configurarNavegacaoImportacao() { telaImportacao.setNavegacao((v) -> trocarTela(telaHome.render())); }

    // Configuração para voltar da tela de backup
    private void configurarNavegacaoBackup() {
        // Aqui o Java infere que telaHome.render() é um Node, então funciona
        telaBackup.setNavegacao((v) -> trocarTela(telaHome.render()));
    }

    private void configurarNavegacaoPainel() {
        telaPainelAcompanhamento.setNavegacao(
                (v) -> trocarTela(telaAberturaOS.render()),
                (osSelecionada) -> {
                    VBox viewGestao = telaGestaoOS.render();
                    trocarTela(viewGestao);
                    if (osSelecionada != null) {
                        telaGestaoOS.editarOrdemExterna(osSelecionada);
                    } else {
                        notificationService.aviso("Selecione uma ordem para editar.");
                    }
                }
        );
    }

    private HBox criarTopBar(Stage stage) {
        HBox topBar = new HBox(15);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);

        Button btnMenu = new Button("☰");
        btnMenu.getStyleClass().add("btn-hamburguer");
        btnMenu.setOnAction(e -> toggleMenu());

        Label lblLogo = new Label("PIMS SUPPORT");
        lblLogo.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: -color-accent;");
        lblLogo.setOnMouseClicked(e -> trocarTela(telaHome.render()));
        lblLogo.setStyle(lblLogo.getStyle() + "-fx-cursor: hand;");

        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        String labelUsuario = "👤 Convidado";
        if (AuthService.getUsuarioLogado() != null) {
            labelUsuario = "👤 " + AuthService.getUsuarioLogado().getNomeCompleto() + " (" + AuthService.getUsuarioLogado().getPerfil() + ")";
        }

        Label lblUser = new Label(labelUsuario);
        lblUser.getStyleClass().add("texto-comum");

        ContextMenu userMenu = new ContextMenu();
        MenuItem itemSair = new MenuItem("Sair do Sistema");
        itemSair.setOnAction(e -> realizarLogoff(stage));
        userMenu.getItems().add(itemSair);

        lblUser.setContextMenu(userMenu);
        lblUser.setOnMouseClicked(e -> userMenu.show(lblUser, javafx.geometry.Side.BOTTOM, 0, 0));

        topBar.getChildren().addAll(btnMenu, lblLogo, spacer, lblUser);
        return topBar;
    }

    private void toggleMenu() {
        if (menuAberto) {
            mainLayout.setLeft(null);
            menuAberto = false;
        } else {
            mainLayout.setLeft(sideMenu);
            menuAberto = true;
        }
    }

    // --- MENU LATERAL ---
    private VBox criarMenuLateralAccordion(Stage stage) {
        VBox sidebarContainer = new VBox();
        sidebarContainer.getStyleClass().add("sidebar");
        sidebarContainer.setPrefWidth(260);
        sidebarContainer.setMinWidth(260);

        Accordion accordion = new Accordion();
        accordion.getStyleClass().add("accordion");

        Usuario user = AuthService.getUsuarioLogado();
        if (user == null) return sidebarContainer;

        // HOME
        TitledPane tpHome = new TitledPane("🏠 INÍCIO", new VBox(
                criarBotaoMenu("Visão Geral", () -> telaHome.render())
        ));

        // DASHBOARDS
        VBox boxDash = new VBox();
        if (user.temAcesso("DASH")) {
            boxDash.getChildren().add(criarBotaoMenu("Kanban Visual", () -> telaGestaoVisual.render(mainLayout)));
        }
        TitledPane tpDash = new TitledPane("📈 DASHBOARDS", boxDash);

        // OPERACIONAL
        VBox boxOper = new VBox();
        if (user.temAcesso("PAINEL")) {
            boxOper.getChildren().add(criarBotaoMenu("Painel Operacional", () -> telaPainelAcompanhamento.render()));
        }
        if (user.temAcesso("ABRIR_OS")) {
            boxOper.getChildren().add(criarBotaoMenu("Abrir Ordem Serviço", () -> telaAberturaOS.render()));
        }
        if (user.temAcesso("GERIR_OS")) {
            boxOper.getChildren().add(criarBotaoMenu("Gerenciar OS", () -> telaGestaoOS.render()));
        }
        TitledPane tpOper = new TitledPane("🔧 OPERACIONAL", boxOper);

        // CADASTROS
        VBox boxCad = new VBox();
        if (user.temAcesso("CADASTROS")) {
            boxCad.getChildren().addAll(
                    criarBotaoMenu("Máquinas e Frota", () -> telaCadastro.render()),
                    criarBotaoMenu("Funcionários", () -> telaFuncionarios.render()),
                    criarBotaoMenu("Áreas e Locais", () -> telaConfiguracao.render()),
                    criarBotaoMenu("Tipos de Serviço", () -> telaTipoAtendimento.render())
            );
        }
        TitledPane tpCad = new TitledPane("🗂️ CADASTROS", boxCad);

        // RELATÓRIOS
        VBox boxRel = new VBox();
        if (user.temAcesso("RELATORIOS")) {
            boxRel.getChildren().add(criarBotaoMenu("Inteligência de Frota", () -> telaListagem.render()));
        }
        TitledPane tpRel = new TitledPane("📊 BI & RELATÓRIOS", boxRel);

        // SISTEMA
        VBox boxSistema = new VBox();
        if (user.getPerfil() == Perfil.ADMIN) {
            boxSistema.getChildren().add(criarBotaoMenu("👥 Usuários", () -> telaUsuarios.render()));
            boxSistema.getChildren().add(criarBotaoMenu("📥 Importar Excel", () -> telaImportacao.render()));
            // BOTÃO DE BACKUP: telaBackup.render() retorna StackPane, mas como StackPane é Node, funciona.
            boxSistema.getChildren().add(criarBotaoMenu("🛡️ Backup & Restore", () -> telaBackup.render()));
        }

        Button btnTemas = new Button("Temas e Cores");
        btnTemas.setMaxWidth(Double.MAX_VALUE);
        btnTemas.getStyleClass().add("menu-btn");
        btnTemas.setOnAction(e -> trocarTela(telaTemas.render()));

        Button btnSair = new Button("🚪 Sair / Logoff");
        btnSair.setMaxWidth(Double.MAX_VALUE);
        btnSair.getStyleClass().add("menu-btn");
        btnSair.setOnAction(e -> realizarLogoff(stage));

        boxSistema.getChildren().addAll(btnTemas, btnSair);
        TitledPane tpSis = new TitledPane("⚙️ SISTEMA", boxSistema);

        accordion.getPanes().add(tpHome);
        if (!boxDash.getChildren().isEmpty()) accordion.getPanes().add(tpDash);
        if (!boxOper.getChildren().isEmpty()) accordion.getPanes().add(tpOper);
        if (!boxCad.getChildren().isEmpty()) accordion.getPanes().add(tpCad);
        if (!boxRel.getChildren().isEmpty()) accordion.getPanes().add(tpRel);
        accordion.getPanes().add(tpSis);

        accordion.setExpandedPane(tpHome);
        sidebarContainer.getChildren().add(accordion);
        VBox.setVgrow(accordion, Priority.ALWAYS);

        return sidebarContainer;
    }

    // Método auxiliar para criar botões do menu
    // Supplier<Node> aceita qualquer método que retorne um Node (VBox, StackPane, etc)
    private Button criarBotaoMenu(String texto, Supplier<Node> telaSupplier) {
        Button btn = new Button(texto);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.getStyleClass().add("menu-btn");

        btn.setOnAction(e -> trocarTela(telaSupplier.get()));

        ContextMenu contextMenu = new ContextMenu();
        MenuItem itemNovaJanela = new MenuItem("↗ Abrir em Nova Janela");
        itemNovaJanela.setStyle("-fx-text-fill: -color-fg-primary;");

        itemNovaJanela.setOnAction(e -> {
            abrirEmNovaJanela(texto, telaSupplier.get());
        });

        contextMenu.getItems().add(itemNovaJanela);
        btn.setContextMenu(contextMenu);

        return btn;
    }

    @Override
    public void stop() {
        applicationContext.close();
        Platform.exit();
    }
}