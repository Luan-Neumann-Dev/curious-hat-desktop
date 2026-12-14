package com.curioushat.service;

import com.curioushat.model.Post;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * Implementação que consome o back-end real do Curious Hat (Supabase / PostgREST),
 * espelhando as funções do hats.ts do projeto web.
 */
public class PostServiceSupabase implements IPostService {

    private final HttpApiClient http = new HttpApiClient();
    private final Gson gson = new Gson();

    private HttpRequest.Builder req(String endpoint) {
        String bearer = SupabaseConfig.isAutenticado()
                ? SupabaseConfig.getAccessToken()
                : SupabaseConfig.SUPABASE_ANON_KEY;
        return http.builder(SupabaseConfig.SUPABASE_URL + endpoint)
                .header("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer " + bearer);
    }

    /** GET na view hats_public, igual ao listarHats()/buscarHats() do hats.ts */
    @Override
    public List<Post> listar(String aba, String busca, String comunidade) throws ApiException {
        StringBuilder q = new StringBuilder("/rest/v1/hats_public?select=*&order=created_at.desc&limit=100");
        if ("anonimos".equals(aba)) q.append("&is_anonymous=eq.true");
        if ("seguindo".equals(aba)) q.append("&is_anonymous=eq.false");
        if (comunidade != null && !comunidade.isBlank()) {
            q.append("&community_name=eq.").append(enc(comunidade));
        }
        if (busca != null && !busca.isBlank()) {
            String termo = enc("*" + busca.trim() + "*");
            q.append("&or=(content.ilike.").append(termo)
             .append(",display_name.ilike.").append(termo)
             .append(",title.ilike.").append(termo)
             .append(",community_name.ilike.").append(termo).append(")");
        }
        HttpResponse<String> res = http.enviar(req(q.toString()).GET().build());
        Type tipoLista = new TypeToken<List<Post>>() {}.getType();
        List<Post> lista = gson.fromJson(res.body(), tipoLista);
        return lista != null ? lista : Collections.emptyList();
    }

    /** POST na tabela hats, igual ao criarHat() do hats.ts. O servidor preenche vulgo e expiração (24h nos anônimos). */
    @Override
    public Post criar(Post post) throws ApiException {
        JsonObject body = new JsonObject();
        body.addProperty("content", post.getContent().trim());
        body.addProperty("is_anonymous", post.isAnonimo());
        if (post.getTitle() != null) body.addProperty("title", post.getTitle().trim());
        if (post.getCommunityName() != null) body.addProperty("community_id", idDaComunidade(post.getCommunityName()));
        try {
            http.enviar(req("/rest/v1/hats")
                    .header("Prefer", "return=minimal")
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                    .build());
        } catch (ApiException e) {
            if (e.getTipo() == ApiException.Tipo.NAO_AUTORIZADO) {
                throw new ApiException(e.getTipo(), e.getStatus(),
                        "O servidor recusou: para postar numa comunidade você precisa ser membro dela (ou sua conta está bloqueada).");
            }
            throw e;
        }
        return post;
    }

    /** GET em communities para achar o id pelo nome (a tabela hats guarda community_id). */
    private String idDaComunidade(String nome) throws ApiException {
        HttpResponse<String> res = http.enviar(req("/rest/v1/communities?select=id&name=eq." + enc(nome)).GET().build());
        JsonArray arr = JsonParser.parseString(res.body()).getAsJsonArray();
        if (arr.isEmpty()) {
            throw new ApiException(ApiException.Tipo.NAO_ENCONTRADO, 404, "A comunidade \"" + nome + "\" não existe no servidor.");
        }
        return arr.get(0).getAsJsonObject().get("id").getAsString();
    }

    /** O banco do Curious Hat não dá permissão de UPDATE em hats (só o autor pode estender via RPC). */
    @Override
    public Post atualizar(Post post) throws ApiException {
        throw new ApiException(ApiException.Tipo.NAO_AUTORIZADO, 403,
                "Hats não podem ser editados no Curious Hat (regra do servidor).");
    }

    @Override
    public boolean suportaEdicao() {
        return false;
    }

    /** POST/DELETE na tabela likes, igual ao alternarFogo() do hats.ts */
    @Override
    public void alternarFogo(Post post) throws ApiException {
        if (post.isLikedByMe()) {
            String endpoint = "/rest/v1/likes?hat_id=eq." + enc(post.getId())
                    + "&user_id=eq." + enc(SupabaseConfig.getCurrentUserId());
            http.enviar(req(endpoint).DELETE().build());
        } else {
            JsonObject body = new JsonObject();
            body.addProperty("hat_id", post.getId());
            try {
                http.enviar(req("/rest/v1/likes")
                    .header("Prefer", "return=minimal")
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                    .build());
            } catch (ApiException e) {
                if (e.getStatus() != 409) throw e; // Fogo já existia (dado em outro lugar)
            }
        }
    }

    /** RPC delete_hat, igual ao excluirHat() do hats.ts */
    @Override
    public void excluir(Post post) throws ApiException {
        JsonObject body = new JsonObject();
        body.addProperty("alvo", post.getId());
        http.enviar(req("/rest/v1/rpc/delete_hat")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build());
    }

    @Override
    public String descricao() {
        return "Supabase (" + SupabaseConfig.getCurrentUserEmail() + ")";
    }

    private static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }
}
