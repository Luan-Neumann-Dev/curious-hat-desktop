package com.curioushat.service;

/**
 * Decide qual back-end usar: Supabase quando o usuário fez login real nele,
 * senão a API REST local. Os controllers sempre pedem o serviço por aqui.
 */
public final class Servicos {

    private static final IPostService API_LOCAL = new PostServiceApi();
    private static final IPostService SUPABASE = new PostServiceSupabase();
    private static final SupabaseAuthService AUTH = new SupabaseAuthService();

    private Servicos() {
    }

    public static IPostService posts() {
        return SupabaseConfig.isAutenticado() ? SUPABASE : API_LOCAL;
    }

    public static SupabaseAuthService auth() {
        return AUTH;
    }
}
