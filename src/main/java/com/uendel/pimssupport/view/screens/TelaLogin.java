package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.model.Usuario;
import com.uendel.pimssupport.service.AuthService;
import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

@Component
public class TelaLogin {

    @Autowired
    private AuthService authService;

    private Consumer<Usuario> onLoginSucesso;

    // Componentes para animação
    private VBox loginCard;
    private TextField txtLogin;
    private PasswordField txtSenha;
    private Label lblMensagem;

    public void setOnLoginSucesso(Consumer<Usuario> onLoginSucesso) {
        this.onLoginSucesso = onLoginSucesso;
    }

    public StackPane render() {
        StackPane root = new StackPane();
        root.setStyle("-fx-background-color: linear-gradient(to bottom right, #2c3e50, #000000);"); // Fundo Elegante

        // --- CARTÃO DE LOGIN ---
        loginCard = new VBox(20);
        loginCard.setMaxWidth(350);
        loginCard.setMaxHeight(400);
        loginCard.setAlignment(Pos.CENTER);
        loginCard.setPadding(new javafx.geometry.Insets(40));
        loginCard.setStyle("-fx-background-color: white; -fx-background-radius: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.3), 20, 0, 0, 0);");

        // Logo / Título
        Label lblLogo = new Label("PIMS SUPPORT");
        lblLogo.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        Label lblSub = new Label("Acesso ao Sistema");
        lblSub.setStyle("-fx-font-size: 14px; -fx-text-fill: #7f8c8d;");

        // Campos
        txtLogin = new TextField();
        txtLogin.setPromptText("Usuário");
        txtLogin.setStyle("-fx-background-radius: 5; -fx-padding: 10; -fx-font-size: 14px;");

        txtSenha = new PasswordField();
        txtSenha.setPromptText("Senha");
        txtSenha.setStyle("-fx-background-radius: 5; -fx-padding: 10; -fx-font-size: 14px;");

        lblMensagem = new Label("");
        lblMensagem.setStyle("-fx-text-fill: #e74c3c; -fx-font-size: 12px;");
        lblMensagem.setWrapText(true);

        Button btnEntrar = new Button("ENTRAR");
        btnEntrar.setMaxWidth(Double.MAX_VALUE);
        btnEntrar.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 10; -fx-background-radius: 5; -fx-cursor: hand;");

        // Efeito Hover no botão
        btnEntrar.setOnMouseEntered(e -> btnEntrar.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 10; -fx-background-radius: 5; -fx-cursor: hand;"));
        btnEntrar.setOnMouseExited(e -> btnEntrar.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 10; -fx-background-radius: 5; -fx-cursor: hand;"));

        btnEntrar.setOnAction(e -> tentarLogin());
        txtSenha.setOnAction(e -> tentarLogin()); // Enter na senha também loga

        loginCard.getChildren().addAll(lblLogo, lblSub, new Separator(), txtLogin, txtSenha, btnEntrar, lblMensagem);

        // Animação de Entrada do Card (Cai de cima)
        TranslateTransition tt = new TranslateTransition(Duration.millis(800), loginCard);
        tt.setFromY(-50);
        tt.setToY(0);
        FadeTransition ft = new FadeTransition(Duration.millis(800), loginCard);
        ft.setFromValue(0);
        ft.setToValue(1);

        ParallelTransition pt = new ParallelTransition(tt, ft);
        pt.play();

        root.getChildren().add(loginCard);
        return root;
    }

    private void tentarLogin() {
        lblMensagem.setText("");
        try {
            Usuario u = authService.login(txtLogin.getText(), txtSenha.getText());
            animarSucesso(u);
        } catch (Exception e) {
            lblMensagem.setText(e.getMessage());
            animarErro();
        }
    }

    // --- ANIMAÇÃO DE ERRO (SHAKE / TREME) ---
    private void animarErro() {
        TranslateTransition tt = new TranslateTransition(Duration.millis(50), loginCard);
        tt.setByX(10);
        tt.setCycleCount(6);
        tt.setAutoReverse(true);

        // Piscar borda vermelha
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, k -> loginCard.setStyle(loginCard.getStyle() + "-fx-border-color: red; -fx-border-width: 2;")),
                new KeyFrame(Duration.millis(300), k -> loginCard.setStyle(loginCard.getStyle().replace("-fx-border-color: red; -fx-border-width: 2;", "")))
        );

        ParallelTransition pt = new ParallelTransition(tt, timeline);
        pt.play();
    }

    // --- ANIMAÇÃO DE SUCESSO (SAÍDA SUAVE) ---
    private void animarSucesso(Usuario u) {
        // 1. Fade Out do Card
        FadeTransition ft = new FadeTransition(Duration.millis(500), loginCard);
        ft.setToValue(0);

        // 2. Scale Down (Diminui)
        ScaleTransition st = new ScaleTransition(Duration.millis(500), loginCard);
        st.setToX(0.8);
        st.setToY(0.8);

        ParallelTransition pt = new ParallelTransition(ft, st);
        pt.setOnFinished(e -> {
            if (onLoginSucesso != null) onLoginSucesso.accept(u);
        });
        pt.play();
    }
}