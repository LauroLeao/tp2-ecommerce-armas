package com.ecommerce.service.storage;

import com.ecommerce.exception.CadastroException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import org.jboss.logging.Logger;
import java.util.UUID;

@ApplicationScoped
public class ArquivoStorageService {
    private static final Logger LOG = Logger.getLogger(ArquivoStorageService.class);

    @Inject
    ObjectStorage storage;
    @Inject
    TransactionSynchronizationRegistry transacao;

    // Cada substituicao recebe uma chave propria, de modo que o rollback preserve o arquivo anterior.
    public String salvar(String prefixo, byte[] conteudo, String tipo) {
        String chave = prefixo + "/" + UUID.randomUUID() + ("image/png".equals(tipo) ? ".png" : ".jpg");
        aposTransacao(status -> {
            if (status != Status.STATUS_COMMITTED) excluirComLog(chave);
        });
        storage.salvar(chave, conteudo, tipo);
        return chave;
    }

    public byte[] recuperar(String chave, byte[] legado) {
        if (chave != null) return storage.buscar(chave);
        if (legado != null && legado.length > 0) return legado;
        throw new CadastroException("Arquivo indisponivel.", 503);
    }

    public void excluirAposCommit(String chave) {
        if (chave == null) return;
        aposTransacao(status -> {
            if (status == Status.STATUS_COMMITTED) excluirComLog(chave);
        });
    }

    private void aposTransacao(java.util.function.IntConsumer acao) {
        transacao.registerInterposedSynchronization(new Synchronization() {
            @Override public void beforeCompletion() {}
            @Override public void afterCompletion(int status) { acao.accept(status); }
        });
    }

    private void excluirComLog(String chave) {
        try {
            storage.excluir(chave);
        } catch (RuntimeException e) {
            // A transacao ja terminou. Nao apagar o arquivo valido antes do commit.
            LOG.errorf("Falha na limpeza do objeto %s. A exclusao deve ser repetida no armazenamento.", chave);
        }
    }
}
