package com.curioushat.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;

/**
 * Camada de transporte HTTP compartilhada pelos serviços.
 * Centraliza timeouts e converte qualquer falha (rede ou status HTTP) em {@link ApiException}.
 */
public class HttpApiClient {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(ApiConfig.CONNECT_TIMEOUT)
            .build();

    public HttpRequest.Builder builder(String url) {
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(ApiConfig.REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
    }

    /** Envia a requisição; lança ApiException em erro de rede ou status >= 400. */
    public HttpResponse<String> enviar(HttpRequest req) throws ApiException {
        try {
            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 400) {
                throw ApiException.doStatus(res.statusCode(), extrairMensagem(res.body()))
                        .comCodigo(extrairCodigo(res.body()));
            }
            return res;
        } catch (HttpConnectTimeoutException e) {
            throw ApiException.conexao("Tempo esgotado ao conectar no servidor. Verifique sua conexão.", e);
        } catch (HttpTimeoutException e) {
            throw ApiException.conexao("O servidor demorou demais para responder.", e);
        } catch (ConnectException e) {
            throw ApiException.conexao("Não foi possível conectar ao servidor. Ele pode estar fora do ar.", e);
        } catch (IOException e) {
            throw ApiException.conexao("Falha de comunicação com o servidor.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.conexao("A requisição foi interrompida.", e);
        }
    }

    /** Lê o código de erro (Supabase Auth usa "error_code"). */
    private String extrairCodigo(String body) {
        try {
            JsonObject o = JsonParser.parseString(body).getAsJsonObject();
            if (o.has("error_code") && o.get("error_code").isJsonPrimitive()) return o.get("error_code").getAsString();
        } catch (Exception ignored) {
            // sem código
        }
        return null;
    }

    /** Lê a mensagem de erro do corpo, aceitando o formato da API local e do Supabase. */
    private String extrairMensagem(String body) {
        try {
            JsonObject o = JsonParser.parseString(body).getAsJsonObject();
            for (String campo : new String[]{"erro", "message", "msg", "error_description", "error"}) {
                if (o.has(campo) && o.get(campo).isJsonPrimitive()) return o.get(campo).getAsString();
            }
        } catch (Exception ignored) {
            // corpo vazio ou não-JSON: usa a mensagem padrão
        }
        return null;
    }
}
