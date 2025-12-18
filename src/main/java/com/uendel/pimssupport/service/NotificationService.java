package com.uendel.pimssupport.service;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    // Onde as notificações vão aparecer (será injetado pelo JavaFxApplication)
    private StackPane rootContainer;
    private VBox toastContainer;

    public void setRootContainer(StackPane rootContainer) {
        this.rootContainer = rootContainer;

        // Cria um container transparente no canto inferior direito
        this.toastContainer = new VBox(10);
        this.toastContainer.setAlignment(Pos.BOTTOM_RIGHT);
        this.toastContainer.setPickOnBounds(false); // Permite clicar através da área vazia
        this.toastContainer.getStyleClass().add("toast-container");

        // Adiciona o container de toasts sobre tudo
        this.rootContainer.getChildren().add(this.toastContainer);
        StackPane.setAlignment(this.toastContainer, Pos.BOTTOM_RIGHT);
    }

    public void mostrar(String titulo, String mensagem, TipoNotificacao tipo) {
        if (rootContainer == null) return;

        Label toast = new Label(titulo + "\n" + mensagem);
        toast.getStyleClass().add("toast");
        toast.getStyleClass().add(tipo.getCssClass());
        toast.setWrapText(true);
        toast.setMaxWidth(300);

        // Adiciona ao container
        toastContainer.getChildren().add(0, toast); // Adiciona no topo da pilha

        // Animação: Aparece -> Espera -> Some
        FadeTransition fadeIn = new FadeTransition(Duration.millis(300), toast);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);

        PauseTransition delay = new PauseTransition(Duration.seconds(3.5));

        FadeTransition fadeOut = new FadeTransition(Duration.millis(500), toast);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);

        SequentialTransition animation = new SequentialTransition(fadeIn, delay, fadeOut);
        animation.setOnFinished(e -> toastContainer.getChildren().remove(toast));
        animation.play();
    }

    // Atalhos rápidos
    public void sucesso(String msg) { mostrar("Sucesso", msg, TipoNotificacao.SUCCESS); }
    public void erro(String msg) { mostrar("Erro", msg, TipoNotificacao.ERROR); }
    public void aviso(String msg) { mostrar("Atenção", msg, TipoNotificacao.WARNING); }
    public void info(String msg) { mostrar("Info", msg, TipoNotificacao.INFO); }

    public enum TipoNotificacao {
        SUCCESS("toast-success"),
        WARNING("toast-warning"),
        ERROR("toast-error"),
        INFO("toast-info");

        private final String cssClass;
        TipoNotificacao(String cssClass) { this.cssClass = cssClass; }
        public String getCssClass() { return cssClass; }
    }
}