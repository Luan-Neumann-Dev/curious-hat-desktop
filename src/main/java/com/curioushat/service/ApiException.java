package com.curioushat.service;

/**
 * Erro de comunicação com a API, já traduzido para uma mensagem amigável.
 * A interface usa o tipo para decidir como reagir (ex.: mostrar "Tentar novamente" em falhas de conexão).
 */
public class ApiException extends Exception {

    public enum Tipo {
        CONEXAO,          // servidor fora do ar, timeout, rede caiu
        DADOS_INVALIDOS,  // 400 / 422
        NAO_AUTORIZADO,   // 401 / 403
        NAO_ENCONTRADO,   // 404
        SERVIDOR          // 5xx ou outros
    }

    private final Tipo tipo;
    private final int status;
    private String codigoServidor;

    public ApiException(Tipo tipo, int status, String mensagem, Throwable causa) {
        super(mensagem, causa);
        this.tipo = tipo;
        this.status = status;
    }

    public ApiException(Tipo tipo, int status, String mensagem) {
        this(tipo, status, mensagem, null);
    }

    public static ApiException conexao(String mensagem, Throwable causa) {
        return new ApiException(Tipo.CONEXAO, 0, mensagem, causa);
    }

    /** Converte um status HTTP de erro em exceção, usando a mensagem do servidor quando houver. */
    public static ApiException doStatus(int status, String mensagemServidor) {
        Tipo tipo;
        String padrao;
        if (status == 400 || status == 422) {
            tipo = Tipo.DADOS_INVALIDOS;
            padrao = "Os dados enviados foram recusados pelo servidor.";
        } else if (status == 401 || status == 403) {
            tipo = Tipo.NAO_AUTORIZADO;
            padrao = "Você não tem permissão para fazer isso.";
        } else if (status == 404) {
            tipo = Tipo.NAO_ENCONTRADO;
            padrao = "Registro não encontrado.";
        } else {
            tipo = Tipo.SERVIDOR;
            padrao = "O servidor encontrou um problema.";
        }
        String msg = (mensagemServidor != null && !mensagemServidor.isBlank()) ? mensagemServidor : padrao;
        return new ApiException(tipo, status, msg + " (HTTP " + status + ")");
    }

    public Tipo getTipo() {
        return tipo;
    }

    public int getStatus() {
        return status;
    }

    /** Código de erro devolvido pelo servidor (ex.: "user_already_exists" no Supabase Auth). */
    public String getCodigoServidor() {
        return codigoServidor;
    }

    public ApiException comCodigo(String codigo) {
        this.codigoServidor = codigo;
        return this;
    }

    public boolean isFalhaDeConexao() {
        return tipo == Tipo.CONEXAO;
    }
}
