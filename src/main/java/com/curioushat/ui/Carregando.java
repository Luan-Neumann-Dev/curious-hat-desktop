package com.curioushat.ui;

import javafx.scene.control.Button;
import javafx.scene.control.ProgressIndicator;

/** Mostra um spinner dentro do próprio botão (sem mudar o tamanho dele) enquanto a requisição roda. */
public final class Carregando {

    private Carregando() {
    }

    public static void botao(Button botao, boolean carregando, String textoCarregando, String textoNormal) {
        if (carregando) {
            ProgressIndicator pi = new ProgressIndicator();
            pi.getStyleClass().add("spinner-botao");
            pi.setPrefSize(14, 14);
            pi.setMaxSize(14, 14);
            botao.setGraphic(pi);
            botao.setText(textoCarregando);
        } else {
            botao.setGraphic(null);
            botao.setText(textoNormal);
        }
        botao.setDisable(carregando);
    }
}
