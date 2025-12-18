package com.uendel.pimssupport.service;

import javafx.scene.Scene;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

@Service
public class ThemeService {

    // Chave para salvar a preferência no sistema
    private static final String PREF_THEME = "app_theme_selection";

    // NOMES DOS ARQUIVOS (Devem bater com a pasta src/main/resources/css/)
    public static final String TEMA_LIGHT = "/css/light.css";
    public static final String TEMA_DARK  = "/css/dark.css";
    public static final String TEMA_CREME = "/css/creme.css";

    // Fallback: Caso não ache o light.css, tenta o styles.css padrão
    private static final String TEMA_PADRAO_FALLBACK = "/css/styles.css";

    private final Preferences prefs;
    private final List<Scene> scenesRegistradas = new ArrayList<>();
    private String temaAtual;

    public ThemeService() {
        this.prefs = Preferences.userNodeForPackage(ThemeService.class);
        // Tenta carregar o último tema salvo, senão usa o Light
        this.temaAtual = prefs.get(PREF_THEME, TEMA_LIGHT);
    }

    public void registrarScene(Scene scene) {
        if (!scenesRegistradas.contains(scene)) {
            scenesRegistradas.add(scene);
        }
        // Aplica o tema assim que a tela é registrada
        aplicarTemaNaScene(scene, temaAtual);
    }

    public void mudarTema(String caminhoCss) {
        this.temaAtual = caminhoCss;

        // Salva a preferência
        prefs.put(PREF_THEME, caminhoCss);

        // Atualiza todas as janelas abertas
        for (Scene scene : scenesRegistradas) {
            aplicarTemaNaScene(scene, caminhoCss);
        }
    }

    public String getTemaAtual() {
        return temaAtual;
    }

    private void aplicarTemaNaScene(Scene scene, String cssPath) {
        try {
            // 1. Tenta encontrar o arquivo do tema solicitado
            URL urlTema = getClass().getResource(cssPath);

            // 2. Se não achou e era o tema Light, tenta o styles.css (Fallback)
            if (urlTema == null && cssPath.equals(TEMA_LIGHT)) {
                System.out.println("Aviso: " + cssPath + " não encontrado. Tentando " + TEMA_PADRAO_FALLBACK);
                urlTema = getClass().getResource(TEMA_PADRAO_FALLBACK);
            }

            // 3. Se ainda for null, é um erro crítico (Arquivo não existe)
            if (urlTema == null) {
                System.err.println("ERRO CRÍTICO: Não foi possível encontrar o arquivo de tema: " + cssPath);
                System.err.println("Verifique se o arquivo está na pasta src/main/resources/css/ e faça um 'Rebuild' no projeto.");
                return; // Aborta para não travar o app
            }

            // 4. Limpa e Aplica
            scene.getStylesheets().clear();
            scene.getStylesheets().add(urlTema.toExternalForm());

            // Debug opcional
            // System.out.println("Tema aplicado: " + urlTema.toExternalForm());

        } catch (Exception e) {
            System.err.println("Erro ao aplicar tema: " + e.getMessage());
            e.printStackTrace();
        }
    }
}