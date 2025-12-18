package com.uendel.pimssupport.view.screens;

import com.uendel.pimssupport.service.BackupService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.function.Consumer;

@Component
public class TelaBackup {

    @Autowired private BackupService backupService;

    private Consumer<Void> onVoltar;
    private StackPane rootPane; // Para loading overlay
    private ProgressIndicator loadingSpinner;

    public void setNavegacao(Consumer<Void> onVoltar) {
        this.onVoltar = onVoltar;
    }

    public StackPane render() {
        rootPane = new StackPane();
        rootPane.getStyleClass().add("painel-fundo");

        // Layout Principal
        VBox layout = new VBox(25);
        layout.setPadding(new Insets(40));
        layout.setAlignment(Pos.TOP_CENTER);

        // Header
        HBox header = new HBox(20);
        header.setAlignment(Pos.CENTER_LEFT);
        Button btnBack = new Button("⬅ Voltar");
        btnBack.getStyleClass().add("button");
        btnBack.setOnAction(e -> { if(onVoltar != null) onVoltar.accept(null); });

        Label title = new Label("Backup e Restauração");
        title.getStyleClass().add("titulo-grande");
        header.getChildren().addAll(btnBack, title);

        layout.getChildren().add(header);

        // Cartões
        HBox cardsContainer = new HBox(40);
        cardsContainer.setAlignment(Pos.CENTER);

        VBox cardBackup = criarCard(
                "💾 Gerar Backup",
                "Salvar cópia de segurança (JSON).",
                "#27ae60", "BAIXAR ARQUIVO"
        );
        Button btnBackup = (Button) cardBackup.getChildren().get(cardBackup.getChildren().size()-1);
        btnBackup.setOnAction(e -> acaoBackup());

        VBox cardRestore = criarCard(
                "♻️ Restaurar",
                "Recuperar dados de um arquivo.",
                "#c0392b", "SELECIONAR ARQUIVO"
        );
        Button btnRestore = (Button) cardRestore.getChildren().get(cardRestore.getChildren().size()-1);
        btnRestore.setOnAction(e -> acaoRestore());

        cardsContainer.getChildren().addAll(cardBackup, cardRestore);
        layout.getChildren().add(cardsContainer);

        rootPane.getChildren().add(layout);

        // Setup Loading
        loadingSpinner = new ProgressIndicator();
        loadingSpinner.setMaxSize(100, 100);
        loadingSpinner.setVisible(false);
        rootPane.getChildren().add(loadingSpinner);

        return rootPane;
    }

    private VBox criarCard(String titulo, String descricao, String cor, String txtBtn) {
        VBox card = new VBox(20);
        card.setPrefSize(350, 250);
        card.getStyleClass().add("card");
        card.setStyle("-fx-background-color: -color-bg-card; -fx-background-radius: 15; -fx-border-color: " + cor + "; -fx-border-width: 4 0 0 0;");
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(20));

        Label t = new Label(titulo); t.setStyle("-fx-font-size: 18px; -fx-font-weight:bold; -fx-text-fill:-color-fg-primary;");
        Label d = new Label(descricao); d.setWrapText(true); d.setStyle("-fx-text-fill:-color-fg-secondary;");

        Region s = new Region(); VBox.setVgrow(s, Priority.ALWAYS);

        Button b = new Button(txtBtn);
        b.setStyle("-fx-background-color: "+cor+"; -fx-text-fill:white; -fx-font-weight:bold; -fx-cursor:hand;");

        card.getChildren().addAll(t, d, s, b);
        return card;
    }

    private void acaoBackup() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Salvar Backup");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));
        fc.setInitialFileName("Backup_PIMS_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".json");
        File file = fc.showSaveDialog(null);

        if (file != null) {
            executarEmBackground(() -> {
                backupService.realizarBackup(file);
                return null;
            }, "Backup salvo com sucesso!");
        }
    }

    private void acaoRestore() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Atenção");
        confirm.setContentText("Isso substituirá todos os dados atuais. Continuar?");
        Optional<ButtonType> res = confirm.showAndWait();

        if (res.isPresent() && res.get() == ButtonType.OK) {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));
            File file = fc.showOpenDialog(null);

            if (file != null) {
                executarEmBackground(() -> {
                    backupService.restaurarBackup(file);
                    return null;
                }, "Sistema restaurado com sucesso!");
            }
        }
    }

    private void executarEmBackground(TaskCallable func, String msgSucesso) {
        setLoading(true);
        Task<Void> task = new Task<>() {
            @Override protected Void call() throws Exception {
                func.call();
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            setLoading(false);
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("Sucesso");
            a.setContentText(msgSucesso);
            a.showAndWait();
        });

        task.setOnFailed(e -> {
            setLoading(false);
            Throwable ex = task.getException();

            // --- CORREÇÃO DO ERRO DE TEXTURA ---
            // Limita o tamanho da mensagem de erro. Se o erro for gigante (como stackoverflow),
            // ele quebra a interface gráfica. Cortamos para 500 caracteres.
            String errorMsg = ex.getMessage();
            if (errorMsg != null && errorMsg.length() > 500) {
                errorMsg = errorMsg.substring(0, 500) + "... (Erro muito longo, verifique o console)";
            } else if (errorMsg == null) {
                errorMsg = "Erro desconhecido: " + ex.getClass().getSimpleName();
            }
            // -----------------------------------

            Alert a = new Alert(Alert.AlertType.ERROR);
            a.setTitle("Erro");
            a.setHeaderText("Falha na operação");
            a.setContentText(errorMsg);
            a.showAndWait();
            ex.printStackTrace(); // Loga o erro completo no console para debug
        });

        new Thread(task).start();
    }

    private void setLoading(boolean on) {
        if (!rootPane.getChildren().isEmpty()) {
            rootPane.getChildren().get(0).setDisable(on); // Desabilita layout
        }
        loadingSpinner.setVisible(on);
    }

    @FunctionalInterface
    interface TaskCallable {
        Void call() throws Exception;
    }
}