package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.service.ThemeService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class TelaTemas {

    @Autowired
    private ThemeService themeService;

    public VBox render() {
        VBox layout = new VBox(30);
        layout.setPadding(new Insets(40));
        layout.getStyleClass().add("painel-fundo"); // Fundo do tema
        layout.setAlignment(Pos.TOP_CENTER);

        // --- 1. CABEÇALHO ---
        VBox header = new VBox(5);
        header.setAlignment(Pos.CENTER);

        Label titulo = new Label("🎨 Personalização Visual");
        titulo.getStyleClass().add("titulo-grande");

        Label sub = new Label("Escolha a aparência que mais lhe agrada. Sua preferência será salva automaticamente.");
        sub.getStyleClass().add("texto-comum");
        sub.setStyle("-fx-opacity: 0.7;");

        header.getChildren().addAll(titulo, sub);

        // --- 2. OPÇÕES DE TEMA (CARDS) ---
        FlowPane containerOpcoes = new FlowPane();
        containerOpcoes.setAlignment(Pos.CENTER);
        containerOpcoes.setHgap(30);
        containerOpcoes.setVgap(30);

        // Botão Light (Padrão)
        Button btnLight = criarCardTema("Modo Claro", "Visual padrão limpo e profissional.", "#ecf0f1", "#2c3e50");
        btnLight.setOnAction(e -> themeService.mudarTema(ThemeService.TEMA_LIGHT));

        // Botão Dark (Noturno)
        Button btnDark = criarCardTema("Modo Escuro", "Conforto visual para ambientes com pouca luz.", "#2c3e50", "#ecf0f1");
        btnDark.setOnAction(e -> themeService.mudarTema(ThemeService.TEMA_DARK));

        // Botão Creme (Soft/Sépia)
        Button btnCreme = criarCardTema("Modo Creme", "Tons pastéis e sépia para leitura confortável.", "#f5f5dc", "#5d4037");
        btnCreme.setOnAction(e -> themeService.mudarTema(ThemeService.TEMA_CREME));

        containerOpcoes.getChildren().addAll(btnLight, btnDark, btnCreme);

        // --- 3. FEEDBACK DO TEMA ATUAL ---
        Label lblAtual = new Label("Tema Ativo: " + identificarNomeTema(themeService.getTemaAtual()));
        lblAtual.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-accent; -fx-font-size: 14px; -fx-padding: 20 0 0 0;");

        layout.getChildren().addAll(header, containerOpcoes, lblAtual);
        return layout;
    }

    // --- MÉTODOS AUXILIARES DE UI ---

    private Button criarCardTema(String titulo, String desc, String corFundoPreview, String corBordaPreview) {
        Button btn = new Button();
        btn.setPrefSize(220, 260);
        btn.getStyleClass().add("card"); // Herda estilo de cartão (fundo branco/dark + sombra)
        btn.setPadding(Insets.EMPTY);    // Remove padding padrão do botão

        VBox content = new VBox(15);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(20));

        // Simulação Visual do Tema (Preview Circular)
        Circle preview = new Circle(45);
        preview.setFill(Color.web(corFundoPreview));
        preview.setStroke(Color.web(corBordaPreview));
        preview.setStrokeWidth(3);
        preview.setEffect(new DropShadow(10, Color.rgb(0,0,0,0.15)));

        Label lTit = new Label(titulo);
        lTit.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: -color-fg-primary;");

        Label lDesc = new Label(desc);
        lDesc.setWrapText(true);
        lDesc.setAlignment(Pos.CENTER);
        lDesc.setStyle("-fx-font-size: 11px; -fx-opacity: 0.7; -fx-text-fill: -color-fg-secondary;");

        content.getChildren().addAll(preview, lTit, lDesc);
        btn.setGraphic(content);

        // Efeito de Interação (Levitação)
        configurarInteracao(btn);

        return btn;
    }

    private void configurarInteracao(Button btn) {
        btn.setOnMouseEntered(e -> {
            btn.setScaleX(1.05);
            btn.setScaleY(1.05);
            btn.setEffect(new DropShadow(20, Color.rgb(0,0,0,0.2))); // Sombra maior
            btn.setStyle("-fx-cursor: hand; -fx-background-color: -color-bg-card;"); // Força cor do card
        });
        btn.setOnMouseExited(e -> {
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
            btn.setEffect(null); // Volta ao normal (sombra do CSS card)
        });
    }

    private String identificarNomeTema(String path) {
        if (path == null) return "Desconhecido";
        if (path.contains("dark")) return "Escuro";
        if (path.contains("creme")) return "Creme";
        return "Claro (Padrão)";
    }
}