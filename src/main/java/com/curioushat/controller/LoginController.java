package com.curioushat.controller;

import com.curioushat.App;
import com.curioushat.service.Servicos;
import com.curioushat.service.SupabaseConfig;
import com.curioushat.ui.Async;
import com.curioushat.ui.Carregando;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Tela de entrada: login real no Supabase (e-mail + senha) ou entrada na API local com um nome. */
public class LoginController {

    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtSenha;
    @FXML private Label lblErro;
    @FXML private Label lblSucesso;
    @FXML private Label lblModo;
    @FXML private Button btnEntrar;
    @FXML private Button btnCadastrar;
    @FXML private Button btnConvidado;

    @FXML
    public void initialize() {
        SupabaseConfig.limparSessao();
        boolean supabase = SupabaseConfig.isConfigurado();
        lblModo.setText(supabase
                ? "Entre com e-mail e senha da sua conta, ou só com um nome para usar a API local."
                : "Digite um nome de usuário para entrar (API REST local).");
        btnCadastrar.setVisible(supabase);
        btnCadastrar.setManaged(supabase);

        String pendente = App.consumirMensagemPendente();
        if (pendente != null) mostrar(lblSucesso, "✅ " + pendente);
    }

    @FXML
    private void handleEntrar() {
        esconder(lblErro);
        esconder(lblSucesso);
        String usuario = txtUsuario.getText() == null ? "" : txtUsuario.getText().trim();
        String senha = txtSenha.getText() == null ? "" : txtSenha.getText();

        if (usuario.length() < 3) {
            mostrar(lblErro, "⚠ Informe seu e-mail ou nome de usuário (mínimo 3 caracteres).");
            return;
        }
        if (usuario.length() > 60) {
            mostrar(lblErro, "⚠ O usuário pode ter no máximo 60 caracteres.");
            return;
        }

        boolean loginReal = SupabaseConfig.isConfigurado() && usuario.contains("@");
        if (!loginReal) {
            App.setUsuarioLogado(usuario);
            App.trocarTela("feed_view");
            return;
        }
        if (senha.isEmpty()) {
            mostrar(lblErro, "⚠ Informe a senha.");
            return;
        }

        setEntrando(true);
        Async.executar(
                () -> Servicos.auth().login(usuario, senha),
                () -> {
                    App.setUsuarioLogado(usuario);
                    App.trocarTela("feed_view");
                },
                erro -> {
                    setEntrando(false);
                    mostrar(lblErro, "⚠ " + Async.mensagem(erro));
                });
    }

    @FXML
    private void handleIrParaCadastro() {
        App.trocarTela("cadastro_view");
    }

    @FXML
    private void handleEntrarConvidado() {
        App.setUsuarioLogado("Pessoa Teste");
        App.trocarTela("feed_view");
    }

    private void setEntrando(boolean entrando) {
        Carregando.botao(btnEntrar, entrando, "Entrando...", "Entrar");
        btnCadastrar.setDisable(entrando);
        btnConvidado.setDisable(entrando);
    }

    private static void mostrar(Label l, String texto) {
        l.setText(texto);
        l.setVisible(true);
        l.setManaged(true);
    }

    private static void esconder(Label l) {
        l.setVisible(false);
        l.setManaged(false);
    }
}
