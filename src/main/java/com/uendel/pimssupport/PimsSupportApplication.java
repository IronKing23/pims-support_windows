package com.uendel.pimssupport;

import com.uendel.pimssupport.model.Perfil;
import com.uendel.pimssupport.model.Usuario;
import com.uendel.pimssupport.repository.UsuarioRepository;
import com.uendel.pimssupport.view.JavaFxApplication;
import javafx.application.Application;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class PimsSupportApplication {

    public static void main(String[] args) {
        // Inicia a aplicação JavaFX (que, por sua vez, inicia o Spring no método init())
        Application.launch(JavaFxApplication.class, args);
    }

    /**
     * Este método roda automaticamente assim que o Spring termina de carregar.
     * Útil para criar dados iniciais se o banco estiver vazio.
     */
    @Bean
    public CommandLineRunner criarAdminPadrao(UsuarioRepository usuarioRepo) {
        return args -> {
            // Verifica se não existe NENHUM usuário no banco
            if (usuarioRepo.count() == 0) {
                Usuario admin = new Usuario();
                admin.setNomeCompleto("Administrador do Sistema");
                admin.setLogin("admin");
                admin.setSenha("admin"); // Senha inicial
                admin.setPerfil(Perfil.ADMIN);
                admin.setAtivo(true);
                admin.setPrimeiroAcesso(true); // Obriga a trocar a senha ao entrar

                usuarioRepo.save(admin);
                System.out.println("=================================================");
                System.out.println(" ADMIN PADRÃO CRIADO AUTOMATICAMENTE ");
                System.out.println(" Login: admin");
                System.out.println(" Senha: admin");
                System.out.println("=================================================");
            }
        };
    }
}