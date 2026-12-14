package com.curioushat.service;

import com.curioushat.model.Post;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/** Implementação que consome a API REST local ({@code com.curioushat.api.LocalApiServer}). */
public class PostServiceApi implements IPostService {

    private final HttpApiClient http = new HttpApiClient();
    private final Gson gson = new Gson();

    private HttpRequest.Builder req(String caminho) {
        return http.builder(ApiConfig.BASE_URL + caminho)
                .header("X-Usuario", enc(Sessao.getUsuario()));
    }

    @Override
    public List<Post> listar(String aba, String busca, String comunidade) throws ApiException {
        String caminho = "/hats?aba=" + enc(aba)
                + "&busca=" + enc(busca)
                + "&comunidade=" + enc(comunidade);
        HttpResponse<String> res = http.enviar(req(caminho).GET().build());
        Type tipoLista = new TypeToken<List<Post>>() {}.getType();
        List<Post> lista = gson.fromJson(res.body(), tipoLista);
        return lista != null ? lista : Collections.emptyList();
    }

    @Override
    public Post criar(Post post) throws ApiException {
        HttpRequest r = req("/hats").POST(HttpRequest.BodyPublishers.ofString(gson.toJson(post))).build();
        return gson.fromJson(http.enviar(r).body(), Post.class);
    }

    @Override
    public Post atualizar(Post post) throws ApiException {
        HttpRequest r = req("/hats/" + enc(post.getId()))
                .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(post)))
                .build();
        return gson.fromJson(http.enviar(r).body(), Post.class);
    }

    @Override
    public void alternarFogo(Post post) throws ApiException {
        HttpRequest r = req("/hats/" + enc(post.getId()) + "/fogo")
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build();
        http.enviar(r);
    }

    @Override
    public void excluir(Post post) throws ApiException {
        http.enviar(req("/hats/" + enc(post.getId())).DELETE().build());
    }

    @Override
    public String descricao() {
        return "API REST local (" + ApiConfig.BASE_URL + ")";
    }

    private static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }
}
