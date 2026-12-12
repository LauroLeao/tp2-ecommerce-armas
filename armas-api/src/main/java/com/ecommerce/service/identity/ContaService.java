package com.ecommerce.service.identity;

import com.ecommerce.exception.CadastroException;
import com.ecommerce.model.Usuario;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import jakarta.ws.rs.ForbiddenException;
import org.jboss.logging.Logger;

import java.util.function.IntConsumer;

@ApplicationScoped
public class ContaService {
    private static final Logger LOG = Logger.getLogger(ContaService.class);
    @Inject IdentityProvider provedor;
    @Inject SecurityIdentity identidade;
    @Inject TransactionSynchronizationRegistry transacao;

    public Usuario usuarioAtual() {
        if (identidade.isAnonymous()) throw new CadastroException("Autenticacao necessaria.", 401);
        Usuario usuario = Usuario.find("keycloakId", identidade.getPrincipal().getName()).firstResult();
        if (usuario == null || !identidade.hasRole(usuario.perfil)) throw new ForbiddenException("Conta nao vinculada.");
        return usuario;
    }

    public String criarNoProvedor(String email, String senha, String nome, String perfil) {
        String id = provedor.criar(email, senha, nome, perfil);
        aposTransacao(status -> {
            if (status != Status.STATUS_COMMITTED) compensar(() -> provedor.excluir(id));
        });
        return id;
    }

    public void atualizarEmail(Usuario conta, String email) {
        if (conta == null || conta.email.equals(email)) return;
        if (conta.keycloakId == null) throw new CadastroException("A conta deve ser migrada antes de alterar o e-mail.", 409);
        String id = conta.keycloakId;
        String anterior = conta.email;
        provedor.atualizarEmail(id, email);
        aposTransacao(status -> {
            if (status != Status.STATUS_COMMITTED) compensar(() -> provedor.atualizarEmail(id, anterior));
        });
        conta.email = email;
    }

    public void excluir(Usuario conta) {
        if (conta == null) return;
        if (conta.keycloakId == null) {
            conta.delete();
            return;
        }
        String id = conta.keycloakId;
        // Desativar primeiro impede novos acessos mesmo se a limpeza definitiva falhar.
        provedor.definirAtivo(id, false);
        aposTransacao(status -> {
            if (status == Status.STATUS_COMMITTED) compensar(() -> provedor.excluir(id));
            else compensar(() -> provedor.definirAtivo(id, true));
        });
        conta.delete();
    }

    private void aposTransacao(IntConsumer acao) {
        transacao.registerInterposedSynchronization(new Synchronization() {
            @Override public void beforeCompletion() {}
            @Override public void afterCompletion(int status) { acao.accept(status); }
        });
    }

    private void compensar(Runnable acao) {
        try { acao.run(); } catch (RuntimeException e) {
            LOG.error("Falha ao reconciliar uma operacao de conta com o Keycloak; a conta deve ser conferida.");
        }
    }
}
