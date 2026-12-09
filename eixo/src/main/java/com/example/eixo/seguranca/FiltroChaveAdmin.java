package com.example.eixo.seguranca;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/**
 * Administrador da plataforma: quem envia o cabeçalho X-Chave-Admin com a chave certa
 * ganha o papel ADMIN (cadastrar oficinas e o primeiro usuário de cada uma).
 * Não é @Component de propósito: só deve rodar dentro das regras de segurança.
 */
public class FiltroChaveAdmin extends OncePerRequestFilter {

    public static final String CABECALHO = "X-Chave-Admin";

    private final byte[] chaveCorreta;

    public FiltroChaveAdmin(String chaveAdmin) {
        this.chaveCorreta = chaveAdmin.getBytes(StandardCharsets.UTF_8);
        if (chaveCorreta.length > 0 && chaveCorreta.length < 32) {
            throw new IllegalStateException("ADMIN_CHAVE precisa ter pelo menos 32 caracteres (ou ficar vazia para desligar)");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String chaveRecebida = request.getHeader(CABECALHO);

        // Chave vazia no .env = acesso de administrador desligado
        if (chaveCorreta.length > 0 && chaveRecebida != null
                && MessageDigest.isEqual(chaveCorreta, chaveRecebida.getBytes(StandardCharsets.UTF_8))) {
            Authentication admin = UsernamePasswordAuthenticationToken.authenticated(
                    "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(admin);
            SecurityContextHolder.setContext(contexto);
        }
        // Chave errada ou ausente: segue sem autenticar; as regras devolvem 401 se a rota exigir login
        chain.doFilter(request, response);
    }
}