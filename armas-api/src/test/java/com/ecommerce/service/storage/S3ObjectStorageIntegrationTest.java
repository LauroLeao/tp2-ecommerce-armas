package com.ecommerce.service.storage;

import com.ecommerce.exception.CadastroException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class S3ObjectStorageIntegrationTest {

    @Test
    @EnabledIfEnvironmentVariable(named = "ARSENAL_S3_VERIFY", matches = "true")
    void deveSalvarRecuperarEExcluirArquivoNoS3Real() {
        S3ObjectStorage storage = new S3ObjectStorage();
        storage.endpoint = System.getenv().getOrDefault("ARSENAL_S3_ENDPOINT", "http://127.0.0.1:8333");
        storage.region = System.getenv().getOrDefault("ARSENAL_S3_REGION", "us-east-1");
        storage.bucket = System.getenv().getOrDefault("ARSENAL_S3_BUCKET", "arsenal-files");
        storage.accessKey = System.getenv("ARSENAL_S3_ACCESS_KEY");
        storage.secretKey = System.getenv("ARSENAL_S3_SECRET_KEY");
        storage.pathStyle = true;
        storage.iniciar();
        String chave = "validacao/" + UUID.randomUUID() + ".txt";
        byte[] dados = "Validacao local de armazenamento S3.".getBytes(StandardCharsets.UTF_8);
        try {
            storage.salvar(chave, dados, "text/plain");
            assertArrayEquals(dados, storage.buscar(chave));
            storage.excluir(chave);
            assertThrows(CadastroException.class, () -> storage.buscar(chave));
        } finally {
            try {
                storage.excluir(chave);
            } finally {
                storage.fechar();
            }
        }
    }
}
