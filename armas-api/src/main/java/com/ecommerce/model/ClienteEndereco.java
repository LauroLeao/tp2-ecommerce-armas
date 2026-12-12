package com.ecommerce.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "cliente_endereco", indexes = @Index(name = "ix_cliente_endereco_cliente", columnList = "cliente_id"))
public class ClienteEndereco extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    public Cliente cliente;

    @Column(length = 40, nullable = false)
    public String rotulo;

    @Column(nullable = false)
    public boolean principal;

    @Column(length = 8)
    public String cep;

    @Column(length = 120, nullable = false)
    public String logradouro;

    @Column(length = 20, nullable = false)
    public String numero;

    @Column(length = 120)
    public String complemento;

    @Column(length = 100, nullable = false)
    public String bairro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "municipio_id", nullable = false)
    public Municipio municipio;
}
