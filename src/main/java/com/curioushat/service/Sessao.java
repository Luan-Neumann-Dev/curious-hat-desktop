package com.curioushat.service;

/** Guarda quem está usando o app nesta execução. */
public final class Sessao {

    private static String usuario = "Pessoa Teste";

    private Sessao() {
    }

    public static String getUsuario() {
        return usuario;
    }

    public static void setUsuario(String u) {
        usuario = u;
    }
}
