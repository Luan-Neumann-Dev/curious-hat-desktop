package com.curioushat.ui;

import javafx.animation.PauseTransition;
import javafx.scene.control.Label;
import javafx.util.Duration;

/** Mostra mensagens rápidas (toast) de sucesso ou erro num Label da tela. */
public final class Feedback {

    private Feedback() {
    }

    public static void sucesso(Label alvo, String msg) {
        mostrar(alvo, "✅ " + msg, "toast-sucesso", 3);
    }

    public static void erro(Label alvo, String msg) {
        mostrar(alvo, "⚠ " + msg, "toast-erro", 6);
    }

    public static void esconder(Label alvo) {
        alvo.setVisible(false);
        alvo.setManaged(false);
    }

    private static void mostrar(Label alvo, String texto, String estilo, int segundos) {
        alvo.setText(texto);
        alvo.getStyleClass().setAll("label", estilo);
        alvo.setVisible(true);
        alvo.setManaged(true);

        PauseTransition timer = new PauseTransition(Duration.seconds(segundos));
        alvo.setUserData(timer); // só o timer mais recente esconde a mensagem
        timer.setOnFinished(e -> {
            if (alvo.getUserData() == timer) esconder(alvo);
        });
        timer.play();
    }
}
