package com.ecommerce.service;

import com.ecommerce.model.Usuario;
import com.ecommerce.service.identity.ContaService;
import com.ecommerce.service.identity.IdentityProvider;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.runtime.LaunchMode;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.util.Locale;
import java.util.Optional;

@ApplicationScoped
public class AdminBootstrap {
    private static final Logger LOG = Logger.getLogger(AdminBootstrap.class);
    @ConfigProperty(name = "arsenal.admin.email") Optional<String> email;
    @ConfigProperty(name = "arsenal.admin.password") Optional<String> senha;
    @ConfigProperty(name = "arsenal.cliente.demo.email") Optional<String> emailDemo;
    @ConfigProperty(name = "arsenal.cliente.demo.password") Optional<String> senhaDemo;
    @Inject IdentityProvider provedor;
    @Inject ContaService contas;

    @Transactional
    void iniciar(@Observes StartupEvent event) {
        if (LaunchMode.current() == LaunchMode.TEST) return;
        if (email.isPresent() && senha.isPresent() && !email.get().isBlank() && !senha.get().isBlank()) {
            garantirConta(email.get(), senha.get(), "ADMIN", true);
        }
        if (emailDemo.isPresent() && senhaDemo.isPresent()) {
            garantirConta(emailDemo.get(), senhaDemo.get(), "CLIENTE", false);
        }
        long pendentes = Usuario.count("keycloakId is null");
        if (pendentes > 0) LOG.warnf("%d conta(s) legada(s) ainda precisam de migracao autorizada.", pendentes);
    }

    private void garantirConta(String email, String senha, String perfil, boolean podeCriar) {
        String normalizado = email.trim().toLowerCase(Locale.ROOT);
        Usuario usuario = Usuario.find("email", normalizado).firstResult();
        if (usuario == null && !podeCriar) return;
        if (usuario != null && usuario.keycloakId != null) return;
        if (usuario != null && (!perfil.equals(usuario.perfil)
                || usuario.senhaHash == null || usuario.senhaHash.isBlank()
                || !BcryptUtil.matches(senha, usuario.senhaHash))) {
            throw new IllegalStateException("A credencial local nao corresponde a conta legada. Migracao preservada.");
        }
        if (podeCriar && senha.length() < 12) throw new IllegalStateException("A senha inicial do administrador deve ter ao menos 12 caracteres.");
        String nome = usuario != null && usuario.cliente != null ? usuario.cliente.nome : "Administrador Arsenal";
        var existente = provedor.buscar(normalizado);
        String id;
        if (existente.isPresent()) {
            if (!existente.get().perfis().contains(perfil)) throw new IllegalStateException("Papel da conta existente diverge.");
            id = existente.get().id();
        } else {
            id = contas.criarNoProvedor(normalizado, senha, nome, perfil);
        }
        // Verifica o login no provedor antes de descartar o hash legado.
        var tokens = provedor.entrar(normalizado, senha);
        provedor.sair(tokens.refreshToken());
        if (usuario == null) {
            usuario = new Usuario();
            usuario.email = normalizado;
            usuario.perfil = perfil;
            usuario.persist();
        }
        usuario.keycloakId = id;
        usuario.senhaHash = "";
        usuario.flush();
        LOG.infof("Conta do perfil %s vinculada ao Keycloak.", perfil);
    }
}
