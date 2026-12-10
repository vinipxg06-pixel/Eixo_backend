package com.example.eixo.seguranca;

import com.example.eixo.excecao.excecoespersonalizadas.MuitasTentativasLogin;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Conta os logins errados por chave (um e-mail ou um IP) dentro de uma janela de 15 minutos.
 * Fica na memória: vale para uma instância da API e zera quando ela reinicia.
 */
@Component
public class LimitarTentativaLogin {

    private static final Duration JANELA = Duration.ofMinutes(15);
    private static final int LIMITE_DE_CHAVES = 10_000;

    private record Falhas(int quantidade, Instant inicio) {}

    private final Map<String, Falhas> falhasPorChave = new ConcurrentHashMap<>();

    /** Lança MuitasTentativasLogin se a chave já errou o máximo permitido dentro da janela. */
    public void verificar(String chave, int maximoDeFalhas) {
        Falhas falhas = falhasPorChave.get(chave);
        if (falhas == null) {
            return;
        }
        if (expirou(falhas)) {
            falhasPorChave.remove(chave);
            return;
        }
        if (falhas.quantidade() >= maximoDeFalhas) {
            throw new MuitasTentativasLogin("Muitas tentativas. Aguarde 15 minutos e tente novamente");
        }
    }

    public void registrarFalha(String chave) {
        // pra evitar que encha a memória testando muitos e-mails diferentes
        if (falhasPorChave.size() > LIMITE_DE_CHAVES) {
            falhasPorChave.values().removeIf(this::expirou);
        }
        falhasPorChave.merge(chave, new Falhas(1, Instant.now()),
                (atual, nova) -> new Falhas(atual.quantidade() + 1, atual.inicio()));
    }

    public void limpar(String chave) {
        falhasPorChave.remove(chave);
    }

    private boolean expirou(Falhas falhas) {
        return falhas.inicio().plus(JANELA).isBefore(Instant.now());
    }
}
