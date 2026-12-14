package com.curioushat.controller;

import com.curioushat.App;
import com.curioushat.model.Comunidades;
import com.curioushat.model.Post;
import com.curioushat.service.Servicos;
import com.curioushat.ui.Async;
import com.curioushat.ui.Feedback;
import com.curioushat.validator.PostValidator;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.Map;

/**
 * Formulário completo de criação/edição de hat (7 campos).
 * Valida com o PostValidator, mostra o erro embaixo de cada campo e só então chama a API (POST ou PUT).
 */
public class FormController {

    @FXML private Label lblTituloFormulario;
    @FXML private TextField txtTitulo;
    @FXML private Label lblErroTitulo;
    @FXML private CheckBox chkAnonimo;
    @FXML private TextField txtAutor;
    @FXML private Label lblErroAutor;
    @FXML private ComboBox<String> cbComunidade;
    @FXML private TextField txtTags;
    @FXML private Label lblErroTags;
    @FXML private TextField txtDuracao;
    @FXML private Label lblErroDuracao;
    @FXML private TextArea txtConteudo;
    @FXML private Label lblContador;
    @FXML private Label lblErroConteudo;
    @FXML private Label lblErroGeral;
    @FXML private ProgressIndicator piSalvando;
    @FXML private Button btnSalvar;
    @FXML private Button btnCancelar;

    private Post postEdicao;

    @FXML
    public void initialize() {
        postEdicao = App.getPostEmEdicao();

        cbComunidade.getItems().add(Comunidades.NENHUMA);
        cbComunidade.getItems().addAll(Comunidades.LISTA);
        cbComunidade.getSelectionModel().selectFirst();

        txtConteudo.textProperty().addListener((o, a, n) -> atualizarContador());
        Feedback.esconder(lblErroGeral);

        if (postEdicao != null) {
            lblTituloFormulario.setText("Editar Hat");
            btnSalvar.setText("💾 Salvar alterações");
            txtTitulo.setText(postEdicao.getTitle());
            chkAnonimo.setSelected(postEdicao.isAnonimo());
            txtAutor.setText(postEdicao.isAnonimo() ? App.getUsuarioLogado() : postEdicao.getDisplayName());
            txtConteudo.setText(postEdicao.getContent());
            txtTags.setText(String.join(" ", postEdicao.getTags()));
            txtDuracao.setText(String.valueOf(postEdicao.getDuracaoHoras() > 0 ? postEdicao.getDuracaoHoras() : 24));
            if (postEdicao.getCommunityName() != null) cbComunidade.getSelectionModel().select(postEdicao.getCommunityName());
        } else {
            lblTituloFormulario.setText("Novo Hat");
            txtAutor.setText(App.getUsuarioLogado());
            txtDuracao.setText("24");
        }

        handleToggleAnonimo();
        atualizarContador();
    }

    @FXML
    private void handleToggleAnonimo() {
        boolean anonimo = chkAnonimo.isSelected();
        txtAutor.setDisable(anonimo);
        if (anonimo) marcarCampo(txtAutor, lblErroAutor, null);
    }

    @FXML
    private void handleSalvar() {
        Feedback.esconder(lblErroGeral);

        Post post = montarPost();
        Map<String, String> erros = PostValidator.validarFormulario(post, txtDuracao.getText(), txtTags.getText());

        marcarCampo(txtTitulo, lblErroTitulo, erros.get("titulo"));
        marcarCampo(txtAutor, lblErroAutor, erros.get("autor"));
        marcarCampo(txtConteudo, lblErroConteudo, erros.get("conteudo"));
        marcarCampo(txtDuracao, lblErroDuracao, erros.get("duracao"));
        marcarCampo(txtTags, lblErroTags, erros.get("tags"));

        if (!erros.isEmpty()) {
            Feedback.erro(lblErroGeral, "Corrija os " + erros.size() + " campo(s) destacado(s) em vermelho.");
            return;
        }

        post.setDuracaoHoras(Integer.parseInt(txtDuracao.getText().trim()));
        post.setTags(PostValidator.separarTags(txtTags.getText()));
        post.setTitle(post.getTitle().trim());
        post.setContent(post.getContent().trim());

        boolean edicao = postEdicao != null;
        setSalvando(true);
        Async.executar(
                () -> edicao ? Servicos.posts().atualizar(post) : Servicos.posts().criar(post),
                salvo -> {
                    App.setMensagemPendente(edicao ? "Hat atualizado com sucesso!" : "Hat publicado com sucesso!");
                    App.trocarTela("feed_view");
                },
                erro -> {
                    // Mantém tudo que o usuário digitou para ele poder tentar de novo
                    setSalvando(false);
                    Feedback.erro(lblErroGeral, "Não foi possível salvar: " + Async.mensagem(erro) + " Clique em salvar para tentar novamente.");
                });
    }

    @FXML
    private void handleCancelar() {
        App.trocarTela("feed_view");
    }

    private Post montarPost() {
        Post post = new Post();
        if (postEdicao != null) {
            post.setId(postEdicao.getId());
            post.setLikes(postEdicao.getLikes());
            post.setLikedByMe(postEdicao.isLikedByMe());
        }
        post.setTitle(txtTitulo.getText());
        post.setAnonimo(chkAnonimo.isSelected());
        post.setDisplayName(txtAutor.getText() == null ? null : txtAutor.getText().trim());
        post.setContent(txtConteudo.getText());
        String com = cbComunidade.getValue();
        post.setCommunityName(com == null || Comunidades.NENHUMA.equals(com) ? null : com);
        return post;
    }

    private void marcarCampo(Control campo, Label lblErro, String msg) {
        campo.getStyleClass().remove("campo-invalido");
        if (msg != null) {
            campo.getStyleClass().add("campo-invalido");
            lblErro.setText("⚠ " + msg);
        } else {
            lblErro.setText("");
        }
    }

    private void atualizarContador() {
        int n = txtConteudo.getText() == null ? 0 : txtConteudo.getText().length();
        lblContador.setText(n + "/" + PostValidator.CONTEUDO_MAX);
        lblContador.getStyleClass().setAll("label", n > PostValidator.CONTEUDO_MAX ? "contador-excedido" : "text-muted");
    }

    private void setSalvando(boolean salvando) {
        piSalvando.setVisible(salvando);
        btnSalvar.setDisable(salvando);
        btnCancelar.setDisable(salvando);
        if (salvando) btnSalvar.setText("Salvando...");
        else btnSalvar.setText(postEdicao != null ? "💾 Salvar alterações" : "➤ Publicar Hat");
    }
}
