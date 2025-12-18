package com.uendel.pimssupport.service;

import com.uendel.pimssupport.model.Usuario;
import com.uendel.pimssupport.repository.UsuarioRepository; // Crie este Repository (padrão JPA)
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Year;
import java.util.Optional;
import java.util.Random;

@Service
public class AuthService {

    @Autowired
    private UsuarioRepository usuarioRepo;

    // Sessão estática para saber quem está logado em qualquer lugar do app
    private static Usuario usuarioLogado;

    public Usuario login(String login, String senha) throws Exception {
        Optional<Usuario> userOpt = usuarioRepo.findByLogin(login);

        if (userOpt.isEmpty()) {
            throw new Exception("Usuário não encontrado.");
        }

        Usuario user = userOpt.get();
        if (!user.isAtivo()) {
            throw new Exception("Usuário inativo. Contate o administrador.");
        }

        if (!user.getSenha().equals(senha)) { // Em produção, usar BCrypt aqui
            throw new Exception("Senha incorreta.");
        }

        usuarioLogado = user;
        return user;
    }

    public void logoff() {
        usuarioLogado = null;
    }

    public static Usuario getUsuarioLogado() {
        return usuarioLogado;
    }

    // Gera senha: ANO + 4 caracteres aleatórios (Ex: 2025XK9L)
    public String gerarSenhaInicial() {
        String ano = String.valueOf(Year.now().getValue());
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < 4; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return ano + sb.toString();
    }

    public void trocarSenha(String novaSenha) {
        if (usuarioLogado != null) {
            usuarioLogado.setSenha(novaSenha);
            usuarioLogado.setPrimeiroAcesso(false);
            usuarioRepo.save(usuarioLogado);
        }
    }

    // Método para admin resetar senha de alguém
    public String resetarSenha(Usuario usuario) {
        String novaSenha = gerarSenhaInicial();
        usuario.setSenha(novaSenha);
        usuario.setPrimeiroAcesso(true);
        usuarioRepo.save(usuario);
        return novaSenha;
    }

    public void salvarNovoUsuario(Usuario u) {
        usuarioRepo.save(u);
    }
}