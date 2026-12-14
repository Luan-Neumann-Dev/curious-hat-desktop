package com.curioushat.service;

import com.curioushat.model.Post;

import java.util.List;

/**
 * Contrato da comunicação com o back-end. A interface gráfica só conhece esta interface,
 * então trocar de back-end (API local x Supabase) não muda nenhum controller.
 */
public interface IPostService {

    /** GET - lista hats da aba, filtrando por texto e comunidade (ambos opcionais). */
    List<Post> listar(String aba, String busca, String comunidade) throws ApiException;

    /** POST - cria um hat. */
    Post criar(Post post) throws ApiException;

    /** PUT/PATCH - atualiza um hat existente. */
    Post atualizar(Post post) throws ApiException;

    /** PATCH (ou POST/DELETE no Supabase) - curte ou descurte. */
    void alternarFogo(Post post) throws ApiException;

    /** DELETE - exclui ("queima") um hat. */
    void excluir(Post post) throws ApiException;

    /** Se o back-end permite editar hats (o Supabase do Curious Hat não tem UPDATE em hats). */
    default boolean suportaEdicao() {
        return true;
    }

    /** Texto mostrado no painel "Status da conexão". */
    String descricao();
}
