package com.curioushat.api;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

/**
 * API REST simulada do Curious Hat (back-end de demonstração).
 *
 * Roda como um processo SEPARADO do app desktop, para que a comunicação seja HTTP de verdade.
 * Os dados ficam em memória (não usa banco), o que o enunciado permite.
 *
 * Rotas:
 *   GET    /api/hats?aba=&busca=&comunidade=   lista os hats (filtra expirados)
 *   POST   /api/hats                           cria um hat
 *   PUT    /api/hats/{id}                      atualiza um hat (só o autor)
 *   PATCH  /api/hats/{id}/fogo                 curte/descurte
 *   DELETE /api/hats/{id}                      exclui ("queima") um hat (só o autor)
 *   GET    /api/health                         verificação de saúde
 *
 * O usuário logado é enviado pelo cliente no cabeçalho X-Usuario (URL-encoded).
 *
 * Uso: java -cp curious-hat-desktop.jar com.curioushat.api.LocalApiServer [porta] [atrasoMs]
 */
public class LocalApiServer {

    private static final Gson GSON = new Gson();
    private static final List<Hat> HATS = new CopyOnWriteArrayList<>();
    private static int atrasoMs = 500;

    /** Registro interno do servidor (não é o mesmo modelo do cliente). */
    private static class Hat {
        String id;
        String dono;
        boolean anonimo;
        String nome;
        String handle;
        String titulo;
        String conteudo;
        String comunidade;
        List<String> tags = new ArrayList<>();
        int duracaoHoras;
        OffsetDateTime criadoEm;
        OffsetDateTime expiraEm;
        Set<String> curtidas = new HashSet<>();
        int respostas;
    }

    public static void main(String[] args) throws IOException {
        int porta = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        if (args.length > 1) atrasoMs = Integer.parseInt(args[1]);

        popularDadosIniciais();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", porta), 0);
        server.createContext("/api/health", ex -> responder(ex, 200, "{\"status\":\"ok\"}"));
        server.createContext("/api/hats", LocalApiServer::rotearHats);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        System.out.println("==============================================");
        System.out.println(" Curious Hat API rodando em http://localhost:" + porta + "/api");
        System.out.println(" Atraso simulado por requisição: " + atrasoMs + " ms");
        System.out.println(" Feche esta janela (ou Ctrl+C) para simular queda do servidor.");
        System.out.println("==============================================");
    }

    // ------------------------------------------------------------------ roteamento

    private static void rotearHats(HttpExchange ex) throws IOException {
        try {
            simularLatencia();
            String metodo = ex.getRequestMethod();
            String caminho = ex.getRequestURI().getPath();          // /api/hats, /api/hats/{id}, /api/hats/{id}/fogo
            String[] partes = caminho.replaceFirst("^/api/hats/?", "").split("/");
            String id = partes.length > 0 && !partes[0].isEmpty() ? partes[0] : null;
            String usuario = usuarioDaRequisicao(ex);
            log(metodo + " " + ex.getRequestURI() + "  (usuario=" + usuario + ")");

            if (id == null && metodo.equals("GET")) {
                listar(ex, usuario);
            } else if (id == null && metodo.equals("POST")) {
                criar(ex, usuario);
            } else if (id != null && partes.length == 1 && metodo.equals("PUT")) {
                atualizar(ex, usuario, id);
            } else if (id != null && partes.length == 1 && metodo.equals("DELETE")) {
                excluir(ex, usuario, id);
            } else if (id != null && partes.length == 2 && partes[1].equals("fogo") && metodo.equals("PATCH")) {
                alternarFogo(ex, usuario, id);
            } else {
                erro(ex, 405, "Rota ou método não suportado: " + metodo + " " + caminho);
            }
        } catch (Exception e) {
            e.printStackTrace();
            erro(ex, 500, "Erro interno no servidor.");
        }
    }

    // ------------------------------------------------------------------ handlers

    private static void listar(HttpExchange ex, String usuario) throws IOException {
        Map<String, String> q = query(ex);
        String aba = q.getOrDefault("aba", "paraVoce");
        String busca = q.getOrDefault("busca", "").trim().toLowerCase();
        String comunidade = q.getOrDefault("comunidade", "");
        OffsetDateTime agora = OffsetDateTime.now();

        JsonArray arr = new JsonArray();
        HATS.stream()
                .filter(h -> h.expiraEm == null || h.expiraEm.isAfter(agora))
                .filter(h -> !"anonimos".equals(aba) || h.anonimo)
                .filter(h -> !"seguindo".equals(aba) || !h.anonimo)
                .filter(h -> comunidade.isEmpty() || comunidade.equalsIgnoreCase(h.comunidade))
                .filter(h -> busca.isEmpty()
                        || contem(h.conteudo, busca) || contem(h.nome, busca)
                        || contem(h.titulo, busca) || h.tags.stream().anyMatch(t -> contem(t, busca)))
                .sorted(Comparator.comparing((Hat h) -> h.criadoEm).reversed())
                .forEach(h -> arr.add(paraJson(h, usuario)));

        responder(ex, 200, GSON.toJson(arr));
    }

    private static void criar(HttpExchange ex, String usuario) throws IOException {
        if (usuario.isBlank()) { erro(ex, 401, "Usuário não informado."); return; }
        JsonObject body = lerCorpo(ex);
        if (body == null) { erro(ex, 400, "Corpo da requisição inválido (JSON esperado)."); return; }

        Hat h = new Hat();
        h.id = UUID.randomUUID().toString();
        h.dono = usuario;
        h.criadoEm = OffsetDateTime.now();
        String problema = aplicarCampos(h, body, usuario);
        if (problema != null) { erro(ex, 400, problema); return; }

        HATS.add(0, h);
        responder(ex, 201, GSON.toJson(paraJson(h, usuario)));
    }

    private static void atualizar(HttpExchange ex, String usuario, String id) throws IOException {
        Hat h = buscar(id);
        if (h == null) { erro(ex, 404, "Hat não encontrado (pode ter expirado ou sido queimado)."); return; }
        if (!h.dono.equals(usuario)) { erro(ex, 403, "Você só pode editar os seus próprios hats."); return; }
        JsonObject body = lerCorpo(ex);
        if (body == null) { erro(ex, 400, "Corpo da requisição inválido (JSON esperado)."); return; }

        String problema = aplicarCampos(h, body, usuario);
        if (problema != null) { erro(ex, 400, problema); return; }
        responder(ex, 200, GSON.toJson(paraJson(h, usuario)));
    }

    private static void alternarFogo(HttpExchange ex, String usuario, String id) throws IOException {
        Hat h = buscar(id);
        if (h == null) { erro(ex, 404, "Hat não encontrado."); return; }
        if (!h.curtidas.remove(usuario)) h.curtidas.add(usuario);
        responder(ex, 200, GSON.toJson(paraJson(h, usuario)));
    }

    private static void excluir(HttpExchange ex, String usuario, String id) throws IOException {
        Hat h = buscar(id);
        if (h == null) { erro(ex, 404, "Hat não encontrado."); return; }
        if (!h.dono.equals(usuario)) { erro(ex, 403, "Você só pode queimar os seus próprios hats."); return; }
        HATS.remove(h);
        responder(ex, 204, null);
    }

    // ------------------------------------------------------------------ regras do servidor

    /** Aplica e valida os campos recebidos. Retorna a mensagem de erro, ou null se estiver tudo ok. */
    private static String aplicarCampos(Hat h, JsonObject b, String usuario) {
        String conteudo = texto(b, "content");
        if (conteudo == null || conteudo.trim().length() < 3) return "O conteúdo precisa ter ao menos 3 caracteres.";
        if (conteudo.length() > 280) return "O conteúdo ultrapassa 280 caracteres.";

        String titulo = texto(b, "title");
        if (titulo != null && titulo.length() > 60) return "O título ultrapassa 60 caracteres.";

        int duracao = b.has("duration_hours") && !b.get("duration_hours").isJsonNull() ? b.get("duration_hours").getAsInt() : 24;
        if (duracao < 1 || duracao > 72) return "A duração deve estar entre 1 e 72 horas.";

        h.anonimo = b.has("is_anonymous") && b.get("is_anonymous").getAsBoolean();
        h.titulo = titulo;
        h.conteudo = conteudo.trim();
        h.comunidade = texto(b, "community_name");
        h.duracaoHoras = duracao;
        h.expiraEm = h.criadoEm.plusHours(duracao);
        h.tags = new ArrayList<>();
        if (b.has("tags") && b.get("tags").isJsonArray()) {
            for (JsonElement t : b.getAsJsonArray("tags")) h.tags.add(t.getAsString());
        }

        if (h.anonimo) {
            h.nome = "Vulgo" + (Math.abs(usuario.hashCode()) % 900 + 100);
            h.handle = null;
        } else {
            String nome = texto(b, "display_name");
            h.nome = (nome == null || nome.isBlank()) ? usuario : nome.trim();
            h.handle = usuario.toLowerCase().replaceAll("[^a-z0-9_]", "");
        }
        return null;
    }

    private static JsonObject paraJson(Hat h, String usuario) {
        JsonObject o = new JsonObject();
        o.addProperty("id", h.id);
        o.addProperty("is_anonymous", h.anonimo);
        o.addProperty("is_mine", h.dono.equals(usuario));
        o.addProperty("display_name", h.nome);
        o.addProperty("author_handle", h.handle);
        o.addProperty("title", h.titulo);
        o.addProperty("content", h.conteudo);
        o.addProperty("community_name", h.comunidade);
        JsonArray tags = new JsonArray();
        h.tags.forEach(tags::add);
        o.add("tags", tags);
        o.addProperty("duration_hours", h.duracaoHoras);
        o.addProperty("created_at", h.criadoEm.toString());
        o.addProperty("expires_at", h.expiraEm != null ? h.expiraEm.toString() : null);
        o.addProperty("likes_count", h.curtidas.size());
        o.addProperty("replies_count", h.respostas);
        o.addProperty("liked_by_me", h.curtidas.contains(usuario));
        return o;
    }

    private static void popularDadosIniciais() {
        semear("ana", false, "Ana Souza", "Prova de cálculo adiada!", "Confirmado pela coordenação: a prova de cálculo foi para semana que vem.", "Faculdade", List.of("#provas"), 48, 3, 2);
        semear("bruno", true, null, "Fofoca do RU", "Dizem que o RU vai voltar a servir estrogonofe às sextas 👀", "Faculdade", List.of("#ru", "#fofoca"), 24, 5, 4);
        semear("carla", false, "Carla Lima", "Vaga de estágio", "Minha empresa abriu vaga de estágio em desenvolvimento desktop, chamem no privado.", "Trabalho", List.of("#estagio"), 72, 2, 1);
        semear("diego", true, null, "Spoiler", "Quem zerou o jogo novo sabe que aquele final não fez sentido nenhum.", "Games", List.of("#games"), 6, 1, 0);
    }

    private static void semear(String dono, boolean anon, String nome, String titulo, String conteudo,
                               String comunidade, List<String> tags, int horas, int curtidas, int respostas) {
        Hat h = new Hat();
        h.id = UUID.randomUUID().toString();
        h.dono = dono;
        h.criadoEm = OffsetDateTime.now().minusMinutes(HATS.size() * 17L + 5);
        JsonObject b = new JsonObject();
        b.addProperty("is_anonymous", anon);
        b.addProperty("display_name", nome);
        b.addProperty("title", titulo);
        b.addProperty("content", conteudo);
        b.addProperty("community_name", comunidade);
        b.addProperty("duration_hours", horas);
        b.add("tags", GSON.toJsonTree(tags));
        aplicarCampos(h, b, dono);
        for (int i = 0; i < curtidas; i++) h.curtidas.add("seed" + i);
        h.respostas = respostas;
        HATS.add(h);
    }

    // ------------------------------------------------------------------ utilitários HTTP

    private static Hat buscar(String id) {
        return HATS.stream().filter(h -> h.id.equals(id)).findFirst().orElse(null);
    }

    private static String usuarioDaRequisicao(HttpExchange ex) {
        String u = ex.getRequestHeaders().getFirst("X-Usuario");
        return u == null ? "" : URLDecoder.decode(u, StandardCharsets.UTF_8);
    }

    private static Map<String, String> query(HttpExchange ex) {
        Map<String, String> mapa = new HashMap<>();
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null) return mapa;
        for (String par : raw.split("&")) {
            String[] kv = par.split("=", 2);
            mapa.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return mapa;
    }

    private static JsonObject lerCorpo(HttpExchange ex) {
        try (InputStream in = ex.getRequestBody()) {
            String s = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return JsonParser.parseString(s).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static String texto(JsonObject o, String campo) {
        return o.has(campo) && !o.get(campo).isJsonNull() ? o.get(campo).getAsString() : null;
    }

    private static boolean contem(String campo, String termo) {
        return campo != null && campo.toLowerCase().contains(termo);
    }

    private static void erro(HttpExchange ex, int status, String msg) throws IOException {
        JsonObject o = new JsonObject();
        o.addProperty("erro", msg);
        log("  -> " + status + " " + msg);
        responder(ex, status, GSON.toJson(o));
    }

    private static void responder(HttpExchange ex, int status, String json) throws IOException {
        if (json == null) {
            ex.sendResponseHeaders(status, -1);
            ex.close();
            return;
        }
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void simularLatencia() {
        if (atrasoMs <= 0) return;
        try { Thread.sleep(atrasoMs); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
    }

    private static void log(String msg) {
        System.out.println("[API] " + msg);
    }
}
