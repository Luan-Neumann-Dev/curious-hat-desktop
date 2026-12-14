package com.curioushat.validator;

import com.curioushat.service.SupabaseAuthService.DadosCadastro;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Regras do cadastro, as mesmas do formulário de perfil do site. */
public final class CadastroValidator {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private CadastroValidator() {
    }

    public static Map<String, String> validar(DadosCadastro d, LocalDate nascimento, String confirmacaoSenha) {
        Map<String, String> erros = new LinkedHashMap<>();

        if (limpar(d.nomeCompleto()).length() < 5) {
            erros.put("nomeCompleto", "Informe seu nome completo (mínimo 5 caracteres).");
        }
        if (!EMAIL.matcher(limpar(d.email())).matches()) {
            erros.put("email", "Informe um endereço de e-mail válido (ex.: nome@dominio.com).");
        }
        if (nascimento == null) {
            erros.put("nascimento", "Informe sua data de nascimento.");
        } else if (nascimento.isAfter(LocalDate.now())) {
            erros.put("nascimento", "A data de nascimento não pode estar no futuro.");
        }
        int nome = limpar(d.nomeNoSite()).length();
        if (nome < 3 || nome > 60) {
            erros.put("nomeNoSite", "Escolha seu Nome no Site (de 3 a 60 caracteres).");
        }
        int vulgo = limpar(d.vulgo()).length();
        if (vulgo < 3 || vulgo > 40) {
            erros.put("vulgo", "Escolha seu Vulgo secreto (de 3 a 40 caracteres).");
        }
        int bio = limpar(d.bio()).length();
        if (bio < 5) {
            erros.put("bio", "Escreva uma bio para o seu perfil (mínimo 5 caracteres).");
        } else if (bio > 160) {
            erros.put("bio", "A bio pode ter no máximo 160 caracteres.");
        }
        String senha = d.senha() == null ? "" : d.senha();
        if (senha.length() < 6) {
            erros.put("senha", "A senha deve ter pelo menos 6 caracteres.");
        } else if (!senha.equals(confirmacaoSenha)) {
            erros.put("confirmacao", "As senhas não são iguais.");
        }
        return erros;
    }

    private static String limpar(String s) {
        return s == null ? "" : s.trim();
    }
}
