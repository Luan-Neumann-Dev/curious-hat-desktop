package com.curioushat.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

/** Login e cadastro no Supabase Auth, iguais ao entrar() e cadastrar() do session.ts do site. */
public class SupabaseAuthService {

    /** Mesmas mensagens do site para os códigos de erro do Supabase Auth. */
    private static final Map<String, String> MENSAGENS = Map.of(
            "invalid_credentials", "E-mail ou senha incorretos. Verifique seus dados ou crie uma conta.",
            "user_already_exists", "Este e-mail já tem uma conta. Volte e faça login.",
            "email_exists", "Este e-mail já tem uma conta. Volte e faça login.",
            "email_address_invalid", "Este endereço de e-mail não é aceito. Tente outro.",
            "email_not_confirmed", "Confirme seu e-mail antes de entrar.",
            "weak_password", "A senha é fraca demais. Use pelo menos 6 caracteres.",
            "over_request_rate_limit", "Muitas tentativas seguidas. Aguarde um pouco e tente de novo.",
            "over_email_send_rate_limit", "Muitas tentativas seguidas. Aguarde um pouco e tente de novo.");

    /** Dados do formulário de cadastro. */
    public record DadosCadastro(String nomeCompleto, String email, String dataNascimento,
                                String nomeNoSite, String vulgo, String bio, String senha) {
    }

    /** Resultado do cadastro: se o Supabase exigir confirmação por e-mail, não vem sessão. */
    public enum ResultadoCadastro { LOGADO, CONFIRMAR_EMAIL }

    private final HttpApiClient http = new HttpApiClient();
    private final Gson gson = new Gson();

    /** POST /auth/v1/token?grant_type=password */
    public void login(String email, String senha) throws ApiException {
        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        body.addProperty("password", senha);

        JsonObject json = enviar("/auth/v1/token?grant_type=password", body);
        guardarSessao(json, email);
    }

    /** POST /auth/v1/signup com os metadados que o trigger handle_new_user usa para criar o perfil. */
    public ResultadoCadastro cadastrar(DadosCadastro d) throws ApiException {
        JsonObject meta = new JsonObject();
        meta.addProperty("account_name", d.nomeNoSite());
        meta.addProperty("handle", d.nomeNoSite().toLowerCase().replaceAll("[^a-z0-9_]", ""));
        meta.addProperty("codename", d.vulgo());
        meta.addProperty("full_name", d.nomeCompleto());
        meta.addProperty("birth_date", d.dataNascimento());
        meta.addProperty("bio", d.bio());

        JsonObject body = new JsonObject();
        body.addProperty("email", d.email());
        body.addProperty("password", d.senha());
        body.add("data", meta);

        JsonObject json = enviar("/auth/v1/signup", body);
        if (!json.has("access_token")) {
            return ResultadoCadastro.CONFIRMAR_EMAIL;
        }
        guardarSessao(json, d.email());
        return ResultadoCadastro.LOGADO;
    }

    private JsonObject enviar(String endpoint, JsonObject body) throws ApiException {
        HttpRequest req = http.builder(SupabaseConfig.SUPABASE_URL + endpoint)
                .header("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build();
        try {
            HttpResponse<String> res = http.enviar(req);
            return JsonParser.parseString(res.body()).getAsJsonObject();
        } catch (ApiException e) {
            String traduzida = e.getCodigoServidor() != null ? MENSAGENS.get(e.getCodigoServidor()) : null;
            if (traduzida != null) throw new ApiException(e.getTipo(), e.getStatus(), traduzida);
            if (!e.isFalhaDeConexao() && e.getTipo() != ApiException.Tipo.SERVIDOR) {
                throw new ApiException(e.getTipo(), e.getStatus(), "O servidor recusou os dados. Verifique e tente novamente.");
            }
            throw e;
        }
    }

    private void guardarSessao(JsonObject json, String email) {
        String token = json.get("access_token").getAsString();
        String userId = json.getAsJsonObject("user").get("id").getAsString();
        SupabaseConfig.setSessao(token, userId, email);
    }
}
