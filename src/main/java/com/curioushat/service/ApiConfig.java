package com.curioushat.service;

import java.time.Duration;

/** Configurações de comunicação com a API REST local. */
public final class ApiConfig {

    /** Pode ser alterada com -Dapi.url=http://outro-host:porta/api */
    public static final String BASE_URL = System.getProperty("api.url", "http://localhost:8080/api");

    /** Tempo máximo para abrir a conexão (servidor fora do ar é detectado rápido). */
    public static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);

    /** Tempo máximo esperando a resposta de uma requisição. */
    public static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(8);

    private ApiConfig() {
    }
}
