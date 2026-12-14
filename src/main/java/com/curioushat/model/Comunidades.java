package com.curioushat.model;

import java.util.List;

/** Comunidades disponíveis (mesma lista usada no composer, no formulário e no filtro lateral). */
public final class Comunidades {

    public static final String NENHUMA = "Sem comunidade";
    public static final List<String> LISTA = List.of("Faculdade", "Trabalho", "Games");

    private Comunidades() {
    }
}
