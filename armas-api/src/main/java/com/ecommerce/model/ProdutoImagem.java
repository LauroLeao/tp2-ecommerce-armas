package com.ecommerce.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class ProdutoImagem extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    // Coluna legada mantida para compatibilidade com o banco existente.
    // Novos arquivos armazenam apenas a chave S3; conteudo fica vazio.
    @Column(name = "object_key", length = 200)
    public String objectKey;

    @JdbcTypeCode(SqlTypes.LONGVARBINARY)
    @Column(nullable = false)
    public byte[] conteudo;

    @Column(nullable = false, length = 20)
    public String tipo;

    public Long getId() {
        return id;
    }
}
