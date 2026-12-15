package com.ecommerce.service.identity;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@ApplicationScoped
public class RecuperacaoSenhaService {
    private static final Logger LOG = Logger.getLogger(RecuperacaoSenhaService.class);
    private static final Duration INTERVALO = Duration.ofMinutes(2);
    private static final int LIMITE_ENDERECOS = 2048;

    private final IdentityProvider provedor;
    private final Map<String, Instant> solicitacoes = new HashMap<>();
    private final ThreadPoolExecutor fila = new ThreadPoolExecutor(
            1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(32));

    public RecuperacaoSenhaService(IdentityProvider provedor) {
        this.provedor = provedor;
    }

    public synchronized void solicitar(String email) {
        Instant agora = Instant.now();
        solicitacoes.values().removeIf(prazo -> !prazo.isAfter(agora));
        if (solicitacoes.containsKey(email) || solicitacoes.size() >= LIMITE_ENDERECOS) return;
        try {
            // A resposta HTTP independe da existência da conta e do tempo de envio SMTP.
            fila.execute(() -> enviar(email));
            solicitacoes.put(email, agora.plus(INTERVALO));
        } catch (RejectedExecutionException e) {
            LOG.warn("Fila de recuperação de senha indisponível.");
        }
    }

    private void enviar(String email) {
        try {
            provedor.enviarRedefinicaoSenha(email);
        } catch (RuntimeException e) {
            LOG.warn("O provedor de identidade não concluiu uma solicitação de recuperação.");
        }
    }

    @PreDestroy
    void encerrar() {
        fila.shutdownNow();
    }
}
