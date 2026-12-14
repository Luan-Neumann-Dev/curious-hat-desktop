package com.curioushat.service;

public class SupabaseConfig {
    // Mesmos valores do .env.local do projeto web (VITE_SUPABASE_URL e VITE_SUPABASE_PUBLISHABLE_KEY).
    // A chave "publishable" é pública por natureza (o site também a envia ao navegador); a segurança vem do RLS.
    public static final String SUPABASE_URL = "https://jeggspzafdqymagvoppd.supabase.co";
    public static final String SUPABASE_ANON_KEY = "sb_publishable_xZH93_gaC4jnMOHuLMexoA_E1KvPWcB";

    private static String accessToken = null;
    private static String currentUserId = null;
    private static String currentUserEmail = null;

    public static boolean isConfigurado() {
        return !SUPABASE_URL.contains("SEU_PROJETO") && !SUPABASE_ANON_KEY.startsWith("SUA_");
    }

    public static String getAccessToken() {
        return accessToken;
    }

    public static void setSessao(String token, String userId, String email) {
        accessToken = token;
        currentUserId = userId;
        currentUserEmail = email;
    }

    public static void limparSessao() {
        accessToken = null;
        currentUserId = null;
        currentUserEmail = null;
    }

    public static String getCurrentUserId() {
        return currentUserId;
    }

    public static String getCurrentUserEmail() {
        return currentUserEmail;
    }

    public static boolean isAutenticado() {
        return accessToken != null && !accessToken.isBlank();
    }
}
