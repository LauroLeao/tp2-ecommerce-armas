package com.ecommerce.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "conta_usuario")
public class Usuario extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, unique = true, length = 160)
    public String email;

    // Coluna legada, sempre vazia nas contas vinculadas ao Keycloak.
    // Conservada temporariamente para a migração não destrutiva do schema de desenvolvimento.
    @Column(nullable = false, length = 100)
    public String senhaHash = "";

    @Column(name = "keycloak_id", unique = true, length = 64)
    public String keycloakId;


    @Column(nullable = false, length = 20)
    public String perfil;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", unique = true)
    public Cliente cliente;
}
