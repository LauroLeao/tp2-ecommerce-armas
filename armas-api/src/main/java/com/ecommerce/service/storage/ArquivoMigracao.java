package com.ecommerce.service.storage;

import com.ecommerce.model.ClienteFoto;
import com.ecommerce.model.ProdutoImagem;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.jboss.logging.Logger;
import java.util.Arrays;
import java.util.List;

@ApplicationScoped
public class ArquivoMigracao {
    private static final Logger LOG = Logger.getLogger(ArquivoMigracao.class);

    @Inject
    EntityManager entityManager;
    @Inject
    ArquivoStorageService arquivos;

    void iniciar(@Observes StartupEvent event) {
        if (LaunchMode.current() != LaunchMode.TEST) migrar();
    }

    // Idempotente: processa somente os registros que ainda possuem o arquivo no banco.
    // Cada arquivo tem uma transacao independente. Se o S3 falhar, os bytes originais permanecem.
    public void migrar() {
        List<Long> imagens = QuarkusTransaction.requiringNew().call(() ->
                entityManager.createQuery("select i.id from ProdutoImagem i where i.objectKey is null", Long.class).getResultList());
        List<Long> fotos = QuarkusTransaction.requiringNew().call(() ->
                entityManager.createQuery("select f.id from ClienteFoto f where f.objectKey is null", Long.class).getResultList());
        int migrados = 0;
        for (Long id : imagens) {
            try {
                QuarkusTransaction.requiringNew().run(() -> {
                    ProdutoImagem imagem = ProdutoImagem.findById(id);
                    if (imagem != null && imagem.objectKey == null && imagem.conteudo.length > 0) {
                        imagem.objectKey = copiar("produtos", imagem.conteudo, imagem.tipo);
                        imagem.conteudo = new byte[0];
                    }
                });
                migrados++;
            } catch (RuntimeException e) {
                LOG.warnf("Imagem legada %d preservada no banco; nova tentativa na proxima inicializacao.", id);
            }
        }
        for (Long id : fotos) {
            try {
                QuarkusTransaction.requiringNew().run(() -> {
                    ClienteFoto foto = ClienteFoto.findById(id);
                    if (foto != null && foto.objectKey == null && foto.conteudo.length > 0) {
                        foto.objectKey = copiar("clientes", foto.conteudo, foto.tipo);
                        foto.conteudo = new byte[0];
                    }
                });
                migrados++;
            } catch (RuntimeException e) {
                LOG.warnf("Foto legada %d preservada no banco; nova tentativa na proxima inicializacao.", id);
            }
        }
        if (!imagens.isEmpty() || !fotos.isEmpty()) {
            LOG.infof("Migracao de arquivos legados: %d de %d processados.", migrados, imagens.size() + fotos.size());
        }
    }

    private String copiar(String prefixo, byte[] conteudo, String tipo) {
        String chave = arquivos.salvar(prefixo, conteudo, tipo);
        if (!Arrays.equals(conteudo, arquivos.recuperar(chave, null))) {
            throw new IllegalStateException("A copia do arquivo nao corresponde ao original.");
        }
        return chave;
    }
}
