package com.curioushat.ui;

import javafx.concurrent.Task;

import java.util.function.Consumer;

/**
 * Executa chamadas à API fora da thread da interface (JavaFX Application Thread),
 * para a tela não congelar. Os callbacks de sucesso/erro voltam para a thread da interface.
 */
public final class Async {

    @FunctionalInterface
    public interface Acao<T> {
        T executar() throws Exception;
    }

    @FunctionalInterface
    public interface AcaoSemRetorno {
        void executar() throws Exception;
    }

    private Async() {
    }

    public static <T> void executar(Acao<T> acao, Consumer<T> aoConcluir, Consumer<Throwable> aoFalhar) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return acao.executar();
            }
        };
        task.setOnSucceeded(e -> aoConcluir.accept(task.getValue()));
        task.setOnFailed(e -> aoFalhar.accept(task.getException()));
        Thread t = new Thread(task, "api-worker");
        t.setDaemon(true);
        t.start();
    }

    public static void executar(AcaoSemRetorno acao, Runnable aoConcluir, Consumer<Throwable> aoFalhar) {
        executar(() -> { acao.executar(); return null; }, ignorado -> aoConcluir.run(), aoFalhar);
    }

    /** Mensagem amigável para mostrar ao usuário. */
    public static String mensagem(Throwable t) {
        return t.getMessage() != null ? t.getMessage() : "Erro inesperado: " + t.getClass().getSimpleName();
    }
}
