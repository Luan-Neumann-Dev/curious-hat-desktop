package com.curioushat.controller;

import com.curioushat.App;
import com.curioushat.service.Servicos;
import com.curioushat.service.SupabaseAuthService.DadosCadastro;
import com.curioushat.service.SupabaseAuthService.ResultadoCadastro;
import com.curioushat.ui.Async;
import com.curioushat.ui.Carregando;
import com.curioushat.ui.Feedback;
import com.curioushat.validator.CadastroValidator;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDate;
import java.util.Map;

/** Cadastro de conta no Supabase Auth (POST /auth/v1/signup), com as mesmas regras do site. */
public class CadastroController {

    @FXML private TextField txtNomeCompleto;
    @FXML private Label lblErroNomeCompleto;
    @FXML private TextField txtEmail;
    @FXML private Label lblErroEmail;
    @FXML private TextField txtNomeNoSite;
    @FXML private Label lblErroNomeNoSite;
    @FXML private TextField txtVulgo;
    @FXML private Label lblErroVulgo;
    @FXML private DatePicker dpNascimento;
    @FXML private Label lblErroNascimento;
    @FXML private PasswordField txtSenha;
    @FXML private Label lblErroSenha;
    @FXML private PasswordField txtConfirmacao;
    @FXML private Label lblErroConfirmacao;
    @FXML private TextArea txtBio;
    @FXML private Label lblContadorBio;
    @FXML private Label lblErroBio;
    @FXML private Label lblErroGeral;
    @FXML private Button btnCriar;
    @FXML private Button btnVoltar;

    @FXML
    public void initialize() {
        Feedback.esconder(lblErroGeral);
        txtBio.textProperty().addListener((o, a, n) -> {
            int len = n == null ? 0 : n.length();
            lblContadorBio.setText(len + "/160");
            lblContadorBio.getStyleClass().setAll("label", len > 160 ? "contador-excedido" : "text-muted");
        });
        // Não deixa escolher datas futuras no calendário
        dpNascimento.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate data, boolean vazio) {
                super.updateItem(data, vazio);
                setDisable(vazio || data.isAfter(LocalDate.now()));
            }
        });
    }

    @FXML
    private void handleCriar() {
        Feedback.esconder(lblErroGeral);
        LocalDate nascimento = lerData();

        DadosCadastro dados = new DadosCadastro(
                txt(txtNomeCompleto), txt(txtEmail),
                nascimento != null ? nascimento.toString() : "",
                txt(txtNomeNoSite), txt(txtVulgo), txt(txtBio), txtSenha.getText());

        Map<String, String> erros = CadastroValidator.validar(dados, nascimento, txtConfirmacao.getText());
        marcar(txtNomeCompleto, lblErroNomeCompleto, erros.get("nomeCompleto"));
        marcar(txtEmail, lblErroEmail, erros.get("email"));
        marcar(dpNascimento, lblErroNascimento, erros.get("nascimento"));
        marcar(txtNomeNoSite, lblErroNomeNoSite, erros.get("nomeNoSite"));
        marcar(txtVulgo, lblErroVulgo, erros.get("vulgo"));
        marcar(txtBio, lblErroBio, erros.get("bio"));
        marcar(txtSenha, lblErroSenha, erros.get("senha"));
        marcar(txtConfirmacao, lblErroConfirmacao, erros.get("confirmacao"));

        if (!erros.isEmpty()) {
            Feedback.erro(lblErroGeral, "Corrija os " + erros.size() + " campo(s) destacado(s) em vermelho.");
            return;
        }

        setCriando(true);
        Async.executar(
                () -> Servicos.auth().cadastrar(dados),
                resultado -> {
                    if (resultado == ResultadoCadastro.LOGADO) {
                        App.setUsuarioLogado(dados.email());
                        App.setMensagemPendente("Conta criada! Bem-vindo ao Curious Hat.");
                        App.trocarTela("feed_view");
                    } else {
                        App.setMensagemPendente("Conta criada! Confirme pelo link enviado ao seu e-mail e depois faça login.");
                        App.trocarTela("login_view");
                    }
                },
                erro -> {
                    setCriando(false);
                    Feedback.erro(lblErroGeral, "Não foi possível criar a conta: " + Async.mensagem(erro));
                });
    }

    @FXML
    private void handleVoltar() {
        App.trocarTela("login_view");
    }

    /** Aceita a data escolhida no calendário ou digitada (dd/mm/aaaa). */
    private LocalDate lerData() {
        try {
            String digitado = dpNascimento.getEditor().getText();
            if (digitado != null && !digitado.isBlank()) {
                return dpNascimento.getConverter().fromString(digitado.trim());
            }
        } catch (Exception ignored) {
            return null;
        }
        return dpNascimento.getValue();
    }

    private void marcar(Control campo, Label lblErro, String msg) {
        campo.getStyleClass().remove("campo-invalido");
        if (msg != null) {
            campo.getStyleClass().add("campo-invalido");
            lblErro.setText("⚠ " + msg);
        } else {
            lblErro.setText("");
        }
    }

    private void setCriando(boolean criando) {
        Carregando.botao(btnCriar, criando, "Criando...", "Criar conta");
        btnVoltar.setDisable(criando);
    }

    private static String txt(TextInputControl c) {
        return c.getText() == null ? "" : c.getText().trim();
    }
}
