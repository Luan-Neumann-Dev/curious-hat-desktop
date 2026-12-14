package com.curioushat.controller;

import com.curioushat.App;
import com.curioushat.model.Comunidades;
import com.curioushat.model.Post;
import com.curioushat.service.ApiException;
import com.curioushat.service.IPostService;
import com.curioushat.service.Servicos;
import com.curioushat.service.SupabaseConfig;
import com.curioushat.ui.Async;
import com.curioushat.ui.Feedback;
import com.curioushat.util.TempoUtil;
import com.curioushat.validator.PostValidator;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.List;
import java.util.Map;

/** Tela principal: lista, busca, filtros, post rápido, curtir, editar e excluir hats. */
public class FeedController {

    @FXML private Label lblUsuarioAtual;
    @FXML private Label lblStatusConexao;
    @FXML private Label lblAvatarComposer;
    @FXML private Label lblErroRapido;
    @FXML private Label lblFeedback;
    @FXML private Label lblContadorRapido;
    @FXML private Label lblTituloPagina;
    @FXML private ProgressIndicator piCarregando;
    @FXML private TextField txtBusca;
    @FXML private TextArea txtNovidade;
    @FXML private CheckBox chkAnonimoRapido;
    @FXML private ComboBox<String> cbComunidade;
    @FXML private Button btnPostar;
    @FXML private Button btnAtualizar;
    @FXML private Button btnTabParaVoce;
    @FXML private Button btnTabSeguindo;
    @FXML private Button btnTabAnonimos;
    @FXML private VBox feedContainer;
    @FXML private VBox comunidadesBox;

    private String abaAtiva = "paraVoce";
    private String comunidadeFiltro = "";
    /** Evita que uma resposta antiga (de uma busca anterior) sobrescreva a mais nova. */
    private int requisicaoAtual = 0;
    private final PauseTransition debounceBusca = new PauseTransition(Duration.millis(350));

    private IPostService service() {
        return Servicos.posts();
    }

    @FXML
    public void initialize() {
        String user = App.getUsuarioLogado();
        lblUsuarioAtual.setText("Conectado: " + user);
        lblAvatarComposer.setText(inicial(user));

        cbComunidade.getItems().add(Comunidades.NENHUMA);
        cbComunidade.getItems().addAll(Comunidades.LISTA);
        cbComunidade.getSelectionModel().selectFirst();

        lblStatusConexao.setText(service().descricao());
        Feedback.esconder(lblFeedback);

        txtNovidade.textProperty().addListener((obs, antigo, novo) -> atualizarContador());
        atualizarContador();
        debounceBusca.setOnFinished(e -> carregarFeed());

        montarFiltroComunidades();

        String pendente = App.consumirMensagemPendente();
        if (pendente != null) Feedback.sucesso(lblFeedback, pendente);

        carregarFeed();
    }

    // ------------------------------------------------------------------ GET: carregar feed

    private void carregarFeed() {
        int minhaRequisicao = ++requisicaoAtual;
        String termo = txtBusca.getText();
        String aba = abaAtiva;
        String comunidade = comunidadeFiltro;

        setCarregando(true);
        if (feedContainer.getChildren().isEmpty() || feedContainer.getChildren().get(0).getStyleClass().contains("erro-box")) {
            feedContainer.getChildren().setAll(mensagemFeed("⏳ Carregando hats..."));
        }

        Async.executar(
                () -> service().listar(aba, termo, comunidade),
                posts -> {
                    if (minhaRequisicao != requisicaoAtual) return;
                    setCarregando(false);
                    lblStatusConexao.setText("● Online - " + service().descricao());
                    renderizar(posts);
                },
                erro -> {
                    if (minhaRequisicao != requisicaoAtual) return;
                    setCarregando(false);
                    mostrarFalhaFeed(erro);
                });
    }

    private void renderizar(List<Post> posts) {
        feedContainer.getChildren().clear();
        if (posts.isEmpty()) {
            feedContainer.getChildren().add(mensagemFeed("Nenhum hat encontrado com esses filtros."));
            return;
        }
        for (Post post : posts) {
            feedContainer.getChildren().add(criarCardHat(post));
        }
    }

    /** Falha de comunicação: mostra o erro com botão de tentar novamente, sem travar o resto do app. */
    private void mostrarFalhaFeed(Throwable erro) {
        boolean conexao = erro instanceof ApiException ae && ae.isFalhaDeConexao();
        lblStatusConexao.setText((conexao ? "● Sem conexão - " : "● Erro - ") + service().descricao());

        VBox box = new VBox(10.0);
        box.getStyleClass().add("erro-box");
        box.setAlignment(Pos.CENTER);

        Label titulo = new Label(conexao ? "📡 Sem conexão com o servidor" : "⚠ Não foi possível carregar os hats");
        titulo.getStyleClass().add("card-title");
        Label detalhe = new Label(Async.mensagem(erro));
        detalhe.getStyleClass().add("text-muted");
        detalhe.setWrapText(true);
        Label dica = new Label("Você pode continuar navegando e tentar de novo quando o servidor voltar.");
        dica.getStyleClass().add("text-muted");
        dica.setWrapText(true);

        Button tentar = new Button("↻ Tentar novamente");
        tentar.getStyleClass().add("btn-purple");
        tentar.setOnAction(e -> carregarFeed());

        box.getChildren().addAll(titulo, detalhe, dica, tentar);
        feedContainer.getChildren().setAll(box);
    }

    // ------------------------------------------------------------------ card de cada hat

    private Node criarCardHat(Post post) {
        HBox card = new HBox(12.0);
        card.getStyleClass().add("hat-card");
        card.setAlignment(Pos.TOP_LEFT);

        Label avatar = new Label();
        if (post.isAnonimo()) {
            avatar.setText("🎩");
            avatar.getStyleClass().add("avatar-anon");
        } else {
            avatar.setText(inicial(post.getDisplayName()));
            avatar.getStyleClass().add("avatar-circle");
        }

        VBox corpo = new VBox(6.0);
        HBox.setHgrow(corpo, Priority.ALWAYS);

        // Linha 1: autor + badge + tempo restante
        HBox topo = new HBox(8.0);
        topo.setAlignment(Pos.CENTER_LEFT);
        if (post.isAnonimo()) {
            Label lblVulgo = new Label("@" + post.getDisplayName());
            lblVulgo.getStyleClass().add("autor-anon");
            Label badgeAnon = new Label("Anônimo");
            badgeAnon.getStyleClass().add("badge-anon");
            topo.getChildren().addAll(lblVulgo, badgeAnon);
        } else {
            Label lblNome = new Label(post.getDisplayName());
            lblNome.getStyleClass().add("autor-nome");
            Label lblHandle = new Label(post.getAuthorHandle() != null ? "@" + post.getAuthorHandle() : "");
            lblHandle.getStyleClass().add("text-muted");
            topo.getChildren().addAll(lblNome, lblHandle);
        }
        Region spacerTopo = new Region();
        HBox.setHgrow(spacerTopo, Priority.ALWAYS);
        topo.getChildren().add(spacerTopo);
        String restante = TempoUtil.restante(post.getExpiresAt());
        if (restante != null) {
            Label badgeTimer = new Label("🕒 " + restante);
            badgeTimer.getStyleClass().add("badge-timer");
            topo.getChildren().add(badgeTimer);
        }
        corpo.getChildren().add(topo);

        if (post.getCommunityName() != null && !post.getCommunityName().isBlank()) {
            Label lblComunidade = new Label("👥 " + post.getCommunityName());
            lblComunidade.getStyleClass().add("text-muted");
            corpo.getChildren().add(lblComunidade);
        }

        if (post.getTitle() != null && !post.getTitle().isBlank()) {
            Label lblTitulo = new Label(post.getTitle());
            lblTitulo.getStyleClass().add("hat-titulo");
            lblTitulo.setWrapText(true);
            corpo.getChildren().add(lblTitulo);
        }

        Label lblConteudo = new Label(post.getContent());
        lblConteudo.getStyleClass().add("text-soft");
        lblConteudo.setWrapText(true);
        corpo.getChildren().add(lblConteudo);

        if (!post.getTags().isEmpty()) {
            Label lblTags = new Label(String.join("  ", post.getTags()));
            lblTags.getStyleClass().add("hat-tags");
            corpo.getChildren().add(lblTags);
        }

        // Ações
        HBox acoes = new HBox(16.0);
        acoes.setAlignment(Pos.CENTER_LEFT);
        acoes.setStyle("-fx-padding: 6 0 0 0;");

        Button btnFogo = new Button("🔥 " + post.getLikes() + (post.getLikes() == 1 ? " Fogo" : " Fogos"));
        btnFogo.getStyleClass().add(post.isLikedByMe() ? "btn-fogo-ativo" : "btn-fogo");
        btnFogo.setOnAction(e -> curtir(post, btnFogo));

        Label lblRespostas = new Label("💬 Respostas (" + post.getRepliesCount() + ")");
        lblRespostas.getStyleClass().add("text-muted");

        Region spacerAcoes = new Region();
        HBox.setHgrow(spacerAcoes, Priority.ALWAYS);
        acoes.getChildren().addAll(btnFogo, lblRespostas, spacerAcoes);

        if (post.isMeu()) {
            Button btnEditar = new Button("✎ Editar");
            btnEditar.getStyleClass().add("btn-editar");
            btnEditar.setOnAction(e -> {
                App.setPostEmEdicao(post);
                App.trocarTela("form_view");
            });

            Button btnQueimar = new Button("🗑 Queimar");
            btnQueimar.getStyleClass().add("btn-queimar");
            btnQueimar.setOnAction(e -> confirmarQueimar(post, btnQueimar));
            if (service().suportaEdicao()) acoes.getChildren().add(btnEditar);
            acoes.getChildren().add(btnQueimar);
        }

        corpo.getChildren().add(acoes);
        card.getChildren().addAll(avatar, corpo);
        return card;
    }

    // ------------------------------------------------------------------ PATCH: curtir

    private void curtir(Post post, Button botao) {
        botao.setDisable(true);
        botao.setText("🔥 ...");
        Async.executar(
                () -> service().alternarFogo(post),
                this::carregarFeed,
                erro -> {
                    botao.setDisable(false);
                    botao.setText("🔥 " + post.getLikes());
                    Feedback.erro(lblFeedback, "Não foi possível curtir: " + Async.mensagem(erro));
                });
    }

    // ------------------------------------------------------------------ DELETE: excluir com confirmação

    private void confirmarQueimar(Post post, Button botao) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Tem certeza que deseja queimar este hat? Essa ação não pode ser desfeita.",
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirmar exclusão");
        alert.setHeaderText("Queimar Hat");
        alert.getDialogPane().getStylesheets().add(App.class.getResource("/com/curioushat/css/style.css").toExternalForm());
        alert.showAndWait().ifPresent(resp -> {
            if (resp != ButtonType.YES) return;
            botao.setDisable(true);
            botao.setText("Queimando...");
            setCarregando(true);
            Async.executar(
                    () -> service().excluir(post),
                    () -> {
                        Feedback.sucesso(lblFeedback, "Hat queimado com sucesso.");
                        carregarFeed();
                    },
                    erro -> {
                        setCarregando(false);
                        botao.setDisable(false);
                        botao.setText("🗑 Queimar");
                        Feedback.erro(lblFeedback, "Não foi possível queimar: " + Async.mensagem(erro));
                    });
        });
    }

    // ------------------------------------------------------------------ POST: post rápido

    @FXML
    private void handlePostarRapido() {
        Feedback.esconder(lblErroRapido);

        Post novo = new Post();
        novo.setAnonimo(chkAnonimoRapido.isSelected());
        novo.setDisplayName(App.getUsuarioLogado());
        novo.setContent(txtNovidade.getText());
        novo.setDuracaoHoras(24);
        String com = cbComunidade.getValue();
        if (com != null && !Comunidades.NENHUMA.equals(com)) novo.setCommunityName(com);

        Map<String, String> erros = PostValidator.validarPostRapido(novo);
        if (!erros.isEmpty()) {
            mostrarErroRapido(erros.values().iterator().next());
            return;
        }
        novo.setContent(novo.getContent().trim());

        btnPostar.setDisable(true);
        btnPostar.setText("Postando...");
        Async.executar(
                () -> service().criar(novo),
                criado -> {
                    btnPostar.setDisable(false);
                    btnPostar.setText("➤ Postar");
                    txtNovidade.clear();
                    Feedback.sucesso(lblFeedback, "Hat publicado!");
                    carregarFeed();
                },
                erro -> {
                    btnPostar.setDisable(false);
                    btnPostar.setText("➤ Postar");
                    // o texto digitado é mantido para o usuário tentar de novo
                    mostrarErroRapido("Não foi possível publicar: " + Async.mensagem(erro) + " Seu texto foi mantido, tente novamente.");
                });
    }

    private void mostrarErroRapido(String msg) {
        lblErroRapido.setText("⚠ " + msg);
        lblErroRapido.setVisible(true);
        lblErroRapido.setManaged(true);
    }

    private void atualizarContador() {
        int n = txtNovidade.getText() == null ? 0 : txtNovidade.getText().length();
        lblContadorRapido.setText(n + "/" + PostValidator.CONTEUDO_MAX);
        lblContadorRapido.getStyleClass().setAll("label", n > PostValidator.CONTEUDO_MAX ? "contador-excedido" : "text-muted");
    }

    @FXML
    private void handleToggleComposerAnonimo() {
        if (chkAnonimoRapido.isSelected()) {
            lblAvatarComposer.setText("🎩");
            lblAvatarComposer.getStyleClass().setAll("label", "avatar-anon");
        } else {
            lblAvatarComposer.setText(inicial(App.getUsuarioLogado()));
            lblAvatarComposer.getStyleClass().setAll("label", "avatar-circle");
        }
    }

    // ------------------------------------------------------------------ filtros (abas, busca, comunidade)

    private void montarFiltroComunidades() {
        comunidadesBox.getChildren().clear();
        adicionarBotaoComunidade("Todas", "");
        for (String c : Comunidades.LISTA) adicionarBotaoComunidade(c, c);
    }

    private void adicionarBotaoComunidade(String texto, String valor) {
        Button b = new Button("👥  " + texto);
        b.setMaxWidth(Double.MAX_VALUE);
        b.getStyleClass().setAll("button", valor.equals(comunidadeFiltro) ? "nav-pill-active" : "nav-pill");
        b.setOnAction(e -> {
            comunidadeFiltro = valor;
            montarFiltroComunidades();
            atualizarTitulo();
            carregarFeed();
        });
        comunidadesBox.getChildren().add(b);
    }

    private void atualizarEstiloAbas() {
        btnTabParaVoce.getStyleClass().setAll("button", "paraVoce".equals(abaAtiva) ? "tab-btn-active" : "tab-btn");
        btnTabSeguindo.getStyleClass().setAll("button", "seguindo".equals(abaAtiva) ? "tab-btn-active" : "tab-btn");
        btnTabAnonimos.getStyleClass().setAll("button", "anonimos".equals(abaAtiva) ? "tab-btn-active" : "tab-btn");
    }

    private void atualizarTitulo() {
        lblTituloPagina.setText(comunidadeFiltro.isEmpty() ? "Página Inicial" : "Comunidade: " + comunidadeFiltro);
    }

    private void trocarAba(String aba) {
        abaAtiva = aba;
        atualizarEstiloAbas();
        carregarFeed();
    }

    @FXML private void handleAbaParaVoce() { trocarAba("paraVoce"); }
    @FXML private void handleAbaSeguindo() { trocarAba("seguindo"); }
    @FXML private void handleAbaAnonimos() { trocarAba("anonimos"); }

    /** Busca enquanto digita, mas espera o usuário parar de digitar (debounce) para não disparar uma requisição por tecla. */
    @FXML
    private void handleFiltrar() {
        debounceBusca.playFromStart();
    }

    @FXML
    private void handleAtualizar() {
        carregarFeed();
    }

    @FXML
    private void handleFocarBusca() {
        txtBusca.requestFocus();
    }

    @FXML
    private void handleInicio() {
        comunidadeFiltro = "";
        txtBusca.clear();
        montarFiltroComunidades();
        atualizarTitulo();
        trocarAba("paraVoce");
    }

    @FXML
    private void handleNovoPost() {
        App.setPostEmEdicao(null);
        App.trocarTela("form_view");
    }

    @FXML
    private void handleSair() {
        SupabaseConfig.limparSessao();
        App.trocarTela("login_view");
    }

    // ------------------------------------------------------------------ auxiliares

    private void setCarregando(boolean carregando) {
        piCarregando.setVisible(carregando);
        btnAtualizar.setDisable(carregando);
    }

    private Label mensagemFeed(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("text-muted");
        l.setStyle("-fx-padding: 30px;");
        return l;
    }

    private static String inicial(String nome) {
        return nome != null && !nome.isBlank() ? nome.trim().substring(0, 1).toUpperCase() : "U";
    }
}
