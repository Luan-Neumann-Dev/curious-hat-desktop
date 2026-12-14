package com.curioushat.validator;

import com.curioushat.model.Post;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Regras de validação dos hats, separadas da interface.
 * Retorna um mapa campo -> mensagem; mapa vazio significa "tudo válido".
 */
public final class PostValidator {

    public static final int TITULO_MIN = 5, TITULO_MAX = 60;
    public static final int NOME_MIN = 3, NOME_MAX = 30;
    public static final int CONTEUDO_MIN = 3, CONTEUDO_MAX = 280;
    public static final int DURACAO_MIN = 1, DURACAO_MAX = 72;
    public static final int MAX_TAGS = 5;

    private static final Pattern NOME_VALIDO = Pattern.compile("[\\p{L}0-9 _.]+");
    private static final Pattern TAG_VALIDA = Pattern.compile("#[\\p{L}0-9_]{2,20}");

    private PostValidator() {
    }

    /** Validação do formulário completo (tela "Novo/Editar Hat"). */
    public static Map<String, String> validarFormulario(Post post, String duracaoTexto, String tagsTexto) {
        Map<String, String> erros = new LinkedHashMap<>();

        // Título: obrigatório + tamanho
        String titulo = limpar(post.getTitle());
        if (titulo.isEmpty()) {
            erros.put("titulo", "O título é obrigatório.");
        } else if (titulo.length() < TITULO_MIN || titulo.length() > TITULO_MAX) {
            erros.put("titulo", "O título deve ter entre " + TITULO_MIN + " e " + TITULO_MAX + " caracteres.");
        }

        // Nome: obrigatório quando não é anônimo + tamanho + formato
        if (!post.isAnonimo()) {
            String nome = limpar(post.getDisplayName());
            if (nome.isEmpty()) {
                erros.put("autor", "Informe o nome de exibição ou marque como anônimo.");
            } else if (nome.length() < NOME_MIN || nome.length() > NOME_MAX) {
                erros.put("autor", "O nome deve ter entre " + NOME_MIN + " e " + NOME_MAX + " caracteres.");
            } else if (!NOME_VALIDO.matcher(nome).matches()) {
                erros.put("autor", "Use apenas letras, números, espaço, ponto ou _.");
            }
        }

        // Conteúdo: obrigatório + tamanho
        validarConteudo(post.getContent(), erros);

        // Duração: obrigatória + formato numérico + intervalo
        String dur = limpar(duracaoTexto);
        if (dur.isEmpty()) {
            erros.put("duracao", "Informe por quantas horas o hat fica no ar.");
        } else {
            try {
                int horas = Integer.parseInt(dur);
                if (horas < DURACAO_MIN || horas > DURACAO_MAX) {
                    erros.put("duracao", "A duração deve ficar entre " + DURACAO_MIN + " e " + DURACAO_MAX + " horas.");
                }
            } catch (NumberFormatException e) {
                erros.put("duracao", "Digite um número inteiro de horas (ex.: 24).");
            }
        }

        // Tags: opcional, mas com formato e quantidade máxima
        List<String> tags = separarTags(tagsTexto);
        if (tags.size() > MAX_TAGS) {
            erros.put("tags", "No máximo " + MAX_TAGS + " tags.");
        } else {
            for (String t : tags) {
                if (!TAG_VALIDA.matcher(t).matches()) {
                    erros.put("tags", "Tag inválida: \"" + t + "\". Use o formato #tag (2 a 20 letras/números).");
                    break;
                }
            }
        }

        return erros;
    }

    /** Validação do post rápido do feed (só o texto). */
    public static Map<String, String> validarPostRapido(Post post) {
        Map<String, String> erros = new LinkedHashMap<>();
        validarConteudo(post.getContent(), erros);
        return erros;
    }

    /** Converte "#a  #b" em ["#a", "#b"]. */
    public static List<String> separarTags(String texto) {
        String t = limpar(texto);
        if (t.isEmpty()) return List.of();
        return Arrays.stream(t.split("[\\s,]+")).filter(s -> !s.isBlank()).collect(Collectors.toList());
    }

    private static void validarConteudo(String conteudo, Map<String, String> erros) {
        String c = limpar(conteudo);
        if (c.isEmpty()) {
            erros.put("conteudo", "Escreva uma mensagem antes de postar!");
        } else if (c.length() < CONTEUDO_MIN) {
            erros.put("conteudo", "A mensagem precisa ter no mínimo " + CONTEUDO_MIN + " caracteres.");
        } else if (c.length() > CONTEUDO_MAX) {
            erros.put("conteudo", "A mensagem ultrapassou o limite de " + CONTEUDO_MAX + " caracteres (" + c.length() + ").");
        }
    }

    private static String limpar(String s) {
        return s == null ? "" : s.trim();
    }
}
