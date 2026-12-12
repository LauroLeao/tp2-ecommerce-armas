package com.ecommerce.service.storage;

import com.ecommerce.exception.CadastroException;
import io.quarkus.arc.profile.UnlessBuildProfile;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import java.net.URI;
import java.time.Duration;

@ApplicationScoped
@UnlessBuildProfile("test")
public class S3ObjectStorage implements ObjectStorage {
    private static final Logger LOG = Logger.getLogger(S3ObjectStorage.class);

    @ConfigProperty(name = "arsenal.storage.endpoint")
    String endpoint;
    @ConfigProperty(name = "arsenal.storage.region")
    String region;
    @ConfigProperty(name = "arsenal.storage.bucket")
    String bucket;
    @ConfigProperty(name = "arsenal.storage.access-key")
    String accessKey;
    @ConfigProperty(name = "arsenal.storage.secret-key")
    String secretKey;
    @ConfigProperty(name = "arsenal.storage.path-style")
    boolean pathStyle;

    private S3Client client;

    @PostConstruct
    void iniciar() {
        client = S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                .forcePathStyle(pathStyle)
                .httpClientBuilder(UrlConnectionHttpClient.builder()
                        .connectionTimeout(Duration.ofSeconds(4)).socketTimeout(Duration.ofSeconds(10)))
                .overrideConfiguration(c -> c.apiCallTimeout(Duration.ofSeconds(20)))
                .build();
    }

    @Override
    public void salvar(String chave, byte[] conteudo, String tipo) {
        try {
            client.putObject(r -> r.bucket(bucket).key(chave).contentType(tipo), RequestBody.fromBytes(conteudo));
        } catch (SdkException e) {
            throw indisponivel("salvar", e);
        }
    }

    @Override
    public byte[] buscar(String chave) {
        try {
            return client.getObjectAsBytes(r -> r.bucket(bucket).key(chave)).asByteArray();
        } catch (SdkException e) {
            throw indisponivel("recuperar", e);
        }
    }

    @Override
    public void excluir(String chave) {
        try {
            client.deleteObject(r -> r.bucket(bucket).key(chave));
        } catch (SdkException e) {
            throw indisponivel("excluir", e);
        }
    }

    private CadastroException indisponivel(String operacao, SdkException erro) {
        LOG.warnf("Object Storage: falha ao %s arquivo (%s).", operacao, erro.getClass().getSimpleName());
        return new CadastroException("O armazenamento de arquivos esta indisponivel. Tente novamente.", 503);
    }

    @PreDestroy
    void fechar() {
        if (client != null) client.close();
    }
}
