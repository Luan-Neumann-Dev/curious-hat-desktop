package com.curioushat;

import com.curioushat.model.Post;
import com.curioushat.service.Sessao;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/** Inicializa a janela e faz a navegação entre as telas (FXML). */
public class App extends Application {

    private static Stage primaryStage;
    private static Post postEmEdicao = null;
    private static String mensagemPendente = null;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        primaryStage.setTitle("Curious Hat");
        primaryStage.setMinWidth(980);
        primaryStage.setMinHeight(640);
        trocarTela("login_view");
        primaryStage.show();
    }

    public static void trocarTela(String nomeFxml) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/com/curioushat/view/" + nomeFxml + ".fxml"));
            Parent root = loader.load();

            Scene scene = primaryStage.getScene();
            if (scene == null) {
                scene = new Scene(root, 1160, 720);
                scene.getStylesheets().add(App.class.getResource("/com/curioushat/css/style.css").toExternalForm());
                primaryStage.setScene(scene);
            } else {
                scene.setRoot(root);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível abrir a tela " + nomeFxml, e);
        }
    }

    public static String getUsuarioLogado() {
        return Sessao.getUsuario();
    }

    public static void setUsuarioLogado(String usuario) {
        Sessao.setUsuario(usuario);
    }

    public static Post getPostEmEdicao() {
        return postEmEdicao;
    }

    public static void setPostEmEdicao(Post post) {
        postEmEdicao = post;
    }

    /** Mensagem de sucesso que a próxima tela deve exibir (ex.: "Hat publicado"). */
    public static String consumirMensagemPendente() {
        String m = mensagemPendente;
        mensagemPendente = null;
        return m;
    }

    public static void setMensagemPendente(String msg) {
        mensagemPendente = msg;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
