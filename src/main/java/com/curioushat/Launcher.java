package com.curioushat;

/**
 * Ponto de entrada do jar executável. Precisa ser uma classe que NÃO estende Application,
 * senão o Java exige o JavaFX no module-path ao rodar com "java -jar".
 */
public class Launcher {
    public static void main(String[] args) {
        App.main(args);
    }
}
